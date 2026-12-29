/*
 * Magnus Launcher - modified version of Zalith Launcher 2 (GPL-3.0)
 */
package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.viewmodel.EventViewModel
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import java.io.File
import java.net.URL
import kotlinx.coroutines.Dispatchers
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
        Cenario()

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(16.dp)
                .width(210.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("MAGNUS", color = Ouro, fontSize = 34.sp, fontWeight = FontWeight.Black)
            Cartaz(onClick = {
                backStackViewModel.mainScreen.navigateTo(
                    screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                    useClassEquality = true
                )
            }) {
                Text(account?.username ?: "Adicionar conta", color = Claro, fontWeight = FontWeight.Bold)
                Text("Trocar nome ou conta", color = Suave, fontSize = 11.sp)
            }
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
            Cartaz(modifier = Modifier.width(220.dp), onClick = { mostrarEventos = true }) {
                val proximo = eventos?.firstOrNull()
                Text("EVENTOS DA STAFF", color = Ouro, fontSize = 11.sp)
                Text(
                    text = when {
                        carregando -> "Carregando..."
                        eventos == null -> "Sem conexão"
                        proximo == null -> "Nenhum evento"
                        else -> proximo.nome
                    },
                    color = Claro, fontSize = 19.sp, fontWeight = FontWeight.Bold
                )
                Text(proximo?.data ?: "", color = Suave, fontSize = 12.sp)
            }
        }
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

@Composable
private fun Cenario() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val u = size.width / 40f
        val chao = size.height - u * 2
        drawRect(Color(0xFFF7E7B0), Offset(u * 28, u * 3), Size(u * 2, u * 2))
        listOf(4, 5, 7, 8, 6, 5, 7, 9, 6, 4).forEachIndexed { i, altura ->
            drawRect(Color(0xFF2B2352), Offset(u * 4 * i, chao - u * altura), Size(u * 4, u * altura))
        }
        for (x in listOf(13f, 17f, 25f)) {
            for (i in 0..3) {
                drawRect(
                    Color(0xFF1F5C55),
                    Offset(u * x - u * (i + 1) / 2, chao - u * (4 - i)),
                    Size(u * (i + 1), u)
                )
            }
        }
        drawRect(Color(0xFFD9D4F2), Offset(0f, chao), Size(size.width, u * 2))
    }
}
