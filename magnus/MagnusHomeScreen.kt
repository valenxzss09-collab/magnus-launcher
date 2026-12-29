/*
 * Magnus Launcher - modified version of Zalith Launcher 2 (GPL-3.0)
 */
package com.movtery.zalithlauncher.ui.screens.content

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.viewmodel.EventViewModel
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

private const val EVENTOS_URL = "__EVENTOS_URL__"

private val Fundo = Color(0xFF171331)
private val Cartao = Color(0xF0211B3D)
private val Ouro = Color(0xFFF4C95D)
private val Claro = Color(0xFFF6F2FF)
private val Suave = Color(0xFFC3BBE0)

private data class Evento(val nome: String, val data: String, val descricao: String)

private suspend fun carregarEventos(): List<Evento>? = withContext(Dispatchers.IO) {
    runCatching {
        val conexao = URL(EVENTOS_URL).openConnection()
        conexao.connectTimeout = 8000
        conexao.readTimeout = 8000
        conexao.useCaches = false
        val lista = JSONArray(conexao.getInputStream().bufferedReader().use { it.readText() })
        List(lista.length()) { i ->
            val item = lista.getJSONObject(i)
            Evento(item.optString("nome"), item.optString("data"), item.optString("descricao"))
        }
    }.getOrNull()
}

private val NIVEIS = listOf("Leve", "Médio", "Pesado")
private val DESCRICOES = listOf(
    "Sem animações e efeitos, wallpaper em baixa resolução",
    "Animações ligadas, wallpaper em HD",
    "Tudo no máximo: efeitos, desfoque, logo animado e wallpaper em resolução cheia"
)

private fun aplicarQualidade(nivel: Int) {
    LauncherSettings.magnusQualidade.save(nivel)
    LauncherSettings.launcherSwapAnimEnabled.save(nivel > 0)
    LauncherSettings.launcherFestivalEffects.save(nivel == 2)
    LauncherSettings.backgroundBlur.save(if (nivel == 2) 10 else 0)
    LauncherSettings.launcherBackgroundOpacity.save(listOf(100, 90, 80)[nivel])
}

private const val PREFIXO = "magnus_wallpaper_"

private fun wallpaperSalvo(pasta: File): File? =
    pasta.listFiles()?.filter { it.name.startsWith(PREFIXO) }?.maxByOrNull { it.name }

private fun apagarWallpapers(pasta: File, manter: File?) {
    pasta.listFiles()?.filter { it.name.startsWith(PREFIXO) && it != manter }?.forEach { it.delete() }
}

@Composable
fun MagnusHomeScreen(
    backStackViewModel: ScreenBackStackViewModel,
    eventViewModel: EventViewModel
) {
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()

    var eventos by remember { mutableStateOf<List<Evento>?>(null) }
    var carregando by remember { mutableStateOf(true) }
    var mostrarEventos by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val nivel = LauncherSettings.magnusQualidade.state
    var mostrarGraficos by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var wallpaper by remember { mutableStateOf(wallpaperSalvo(context.filesDir)) }
    val escolherWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val novo = withContext(Dispatchers.IO) {
                    runCatching {
                        val destino = File(context.filesDir, PREFIXO + System.currentTimeMillis())
                        context.contentResolver.openInputStream(uri)!!.use { entrada ->
                            destino.outputStream().use { entrada.copyTo(it) }
                        }
                        apagarWallpapers(context.filesDir, destino)
                        destino
                    }.getOrNull()
                }
                if (novo != null) wallpaper = novo
            }
        }
    }

    LaunchedEffect(Unit) {
        eventos = carregarEventos()
        carregando = false
    }

    fun abrirAjustes(controles: Boolean) {
        backStackViewModel.settingsScreen.navigateTo(
            if (controles) NormalNavKey.Settings.ControlManager else NormalNavKey.Settings.Game
        )
        backStackViewModel.mainScreen.removeAndNavigateTo(
            removes = backStackViewModel.clearBeforeNavKeys,
            screenKey = backStackViewModel.settingsScreen
        )
    }

    fun abrirPastas() {
        val atual = version
        if (atual == null) {
            backStackViewModel.navigateToDownload()
            return
        }
        val pasta = atual.getGameDir()
        listOf("mods", "resourcepacks", "shaderpacks", "saves", "screenshots", "config")
            .forEach { File(pasta, it).mkdirs() }
        eventViewModel.sendEvent(EventViewModel.Event.OpenFileManager(rootPath = pasta.absolutePath))
    }

    Box(modifier = Modifier.fillMaxSize().background(Fundo)) {
        wallpaper?.let { arquivo ->
            val pedido = remember(arquivo, nivel) {
                val builder = ImageRequest.Builder(context).data(arquivo)
                if (nivel == 0) builder.size(640, 360)
                if (nivel == 1) builder.size(1280, 720)
                if (nivel == 2) builder.size(coil3.size.Size.ORIGINAL)
                builder.build()
            }
            AsyncImage(
                model = pedido,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Atalho("Gráficos: " + NIVEIS[nivel]) { mostrarGraficos = true }
            Atalho("Wallpaper") { escolherWallpaper.launch("image/*") }
            if (wallpaper != null) {
                Atalho("Tirar wallpaper") {
                    apagarWallpapers(context.filesDir, null)
                    wallpaper = null
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .width(210.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Cartaz(onClick = {
                backStackViewModel.mainScreen.navigateTo(
                    screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                    useClassEquality = true
                )
            }) {
                Text(account?.username ?: "Adicionar conta", color = Claro, fontWeight = FontWeight.Bold)
                Text("Trocar nome ou conta", color = Suave, fontSize = 11.sp)
            }
            Logo(animado = nivel == 2, modifier = Modifier.align(Alignment.CenterHorizontally))
            Button(
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ouro, contentColor = Color(0xFF1D1638)),
                onClick = {
                    val atual = version
                    if (atual == null) {
                        backStackViewModel.navigateToDownload()
                    } else {
                        eventViewModel.sendEvent(EventViewModel.Event.Launch.Game(atual))
                    }
                }
            ) {
                Text(if (version == null) "BAIXAR JOGO" else "JOGAR", fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            Text(version?.getVersionName() ?: "Nenhuma instância", color = Claro, fontSize = 11.sp)
        }

        Column(
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Atalho("Instâncias") {
                    backStackViewModel.mainScreen.removeAndNavigateTo(
                        remove = NestedNavKey.VersionSettings::class,
                        screenKey = NormalNavKey.VersionsManager
                    )
                }
                Atalho("Pastas") { abrirPastas() }
                Atalho("Ajustes") { abrirAjustes(false) }
                Atalho("Controles") { abrirAjustes(true) }
            }
            Cartaz(modifier = Modifier.width(170.dp), onClick = { mostrarEventos = true }) {
                val proximo = eventos?.firstOrNull()
                Text("EVENTOS DA STAFF", color = Ouro, fontSize = 9.sp)
                Text(
                    text = when {
                        carregando -> "Carregando..."
                        eventos == null -> "Sem conexão"
                        proximo == null -> "Nenhum evento"
                        else -> proximo.nome
                    },
                    color = Claro, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
                Text(proximo?.data ?: "", color = Suave, fontSize = 10.sp)
            }
        }
    }

    if (mostrarGraficos) {
        AlertDialog(
            onDismissRequest = { mostrarGraficos = false },
            title = { Text("Gráficos do launcher") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NIVEIS.forEachIndexed { i, nome ->
                        TextButton(onClick = {
                            aplicarQualidade(i)
                            mostrarGraficos = false
                        }) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(if (i == nivel) "$nome (atual)" else nome, fontWeight = FontWeight.Bold)
                                Text(DESCRICOES[i])
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { mostrarGraficos = false }) { Text("Fechar") } }
        )
    }

    if (mostrarEventos) {
        AlertDialog(
            onDismissRequest = { mostrarEventos = false },
            title = { Text("Eventos") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val lista = eventos.orEmpty()
                    if (lista.isEmpty()) Text("Nenhum evento para mostrar.")
                    lista.forEach {
                        Column {
                            Text(it.nome, fontWeight = FontWeight.Bold)
                            Text(it.data)
                            Text(it.descricao)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { mostrarEventos = false }) { Text("Fechar") } }
        )
    }
}

@Composable
private fun Logo(animado: Boolean, modifier: Modifier) {
    val escala = if (animado) {
        val transicao = rememberInfiniteTransition(label = "logo")
        val valor by transicao.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
            label = "escala"
        )
        valor
    } else 1f
    Image(
        painter = painterResource(R.drawable.magnus_logo),
        contentDescription = "Magnus SMP",
        modifier = modifier
            .width(140.dp)
            .height(70.dp)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
    )
}

@Composable
private fun Cartaz(
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Cartao)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) { content() }
}

@Composable
private fun Atalho(texto: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Cartao, contentColor = Claro)
    ) { Text(texto, fontSize = 12.sp) }
}
