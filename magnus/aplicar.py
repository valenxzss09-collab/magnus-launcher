"""Aplica as mudancas do Magnus sobre o codigo do Zalith Launcher 2."""
import os
import pathlib
import re
import shutil
import sys

raiz = pathlib.Path(sys.argv[1]).resolve()
aqui = pathlib.Path(__file__).resolve().parent
src = raiz / "ZalithLauncher/src/main/java/com/movtery/zalithlauncher"


def trocar(arquivo, antigo, novo):
    texto = arquivo.read_text(encoding="utf-8")
    if antigo not in texto:
        sys.exit(f"ERRO: trecho nao encontrado em {arquivo.name}: {antigo!r}")
    arquivo.write_text(texto.replace(antigo, novo, 1), encoding="utf-8")


# 1. Nome e identificador do app
props = raiz / "ZalithLauncher/gradle.properties"
trocar(props, "launcher_name=ZalithLauncher", "launcher_name=MagnusLauncher")
trocar(props, "launcher_app_name=Zalith Launcher", "launcher_app_name=Magnus Launcher")
trocar(props, "launcher_short_name=ZL2", "launcher_short_name=Magnus")
trocar(raiz / "ZalithLauncher/build.gradle.kts",
       "applicationId = zalithPackageName", 'applicationId = "com.magnus.launcher"')

# 2. Tela inicial
repo = os.environ.get("GITHUB_REPOSITORY", "usuario/repositorio")
ramo = os.environ.get("GITHUB_REF_NAME", "main")
tela = (aqui / "MagnusHomeScreen.kt").read_text(encoding="utf-8")
tela = tela.replace("__EVENTOS_URL__", f"https://raw.githubusercontent.com/{repo}/{ramo}/eventos.json")
(src / "ui/screens/content/MagnusHomeScreen.kt").write_text(tela, encoding="utf-8")

main_screen = src / "ui/screens/main/MainScreen.kt"
texto = main_screen.read_text(encoding="utf-8")
inicio = texto.index("entry<NormalNavKey.LauncherMain> {")
fim = texto.index("entry<", inicio + 10)
novo = """entry<NormalNavKey.LauncherMain> {
                    com.movtery.zalithlauncher.ui.screens.content.MagnusHomeScreen(
                        backStackViewModel = screenBackStackModel,
                        eventViewModel = eventViewModel
                    )
                }
                """
main_screen.write_text(texto[:inicio] + novo + texto[fim:], encoding="utf-8")

# 3. Sem aviso de atualizacao do Zalith; identificacao exigida pela licenca na abertura
trocar(src / "ui/activities/MainActivity.kt", "launcherUpgradeViewModel.checkOnAppStart()",
       'android.widget.Toast.makeText(this@MainActivity, "Magnus Launcher: versão não oficial modificada '
       'do Zalith Launcher 2", android.widget.Toast.LENGTH_LONG).show()')

# Identificacao tambem na tela de abertura
splash = src / "ui/screens/splash/SplashScreen.kt"
trocar(splash, "    NavStateHost(rootKey = screenViewModel.splashScreen) {",
       "    Box(Modifier.fillMaxSize()) {\n    NavStateHost(rootKey = screenViewModel.splashScreen) {")
trocar(splash, "            screenViewModel = screenViewModel\n        )\n    }\n}",
       "            screenViewModel = screenViewModel\n        )\n    }\n"
       "        androidx.compose.material3.Text(\n"
       "            text = \"Versão não oficial modificada do Zalith Launcher 2\",\n"
       "            color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,\n"
       "            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)\n"
       "        )\n    }\n}")

# 4. Cria as pastas normais do Minecraft ao abrir o jogo
trocar(src / "game/launch/GameLauncher.kt", "val gameDirPath = version.getGameDir()\n",
       'val gameDirPath = version.getGameDir()\n'
       '        listOf("mods", "resourcepacks", "shaderpacks", "saves", "screenshots", '
       '"config", "logs", "crash-reports")\n'
       '            .forEach { File(gameDirPath, it).mkdirs() }\n')

# 5. Icone, logo e nome no topo
res = raiz / "ZalithLauncher/src/main/res"
(res / "drawable-nodpi").mkdir(exist_ok=True)
shutil.copy(aqui / "logo.png", res / "drawable-nodpi/magnus_logo.png")
shutil.copy(aqui / "icone.png", res / "drawable-nodpi/magnus_icone_frente.png")
(res / "mipmap-anydpi-v26/magnus_icone.xml").write_text(
    '<?xml version="1.0" encoding="utf-8"?>\n'
    '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
    '    <background android:drawable="@android:color/black" />\n'
    '    <foreground android:drawable="@drawable/magnus_icone_frente" />\n'
    '</adaptive-icon>\n', encoding="utf-8")
trocar(raiz / "ZalithLauncher/src/main/AndroidManifest.xml",
       'android:icon="@mipmap/ic_launcher"', 'android:icon="@mipmap/magnus_icone"')
trocar(main_screen, "text = BuildKeys.LAUNCHER_IDENTIFIER,", "text = BuildKeys.LAUNCHER_NAME,")

# 6. Graficos: o app comeca no Leve
ajustes = src / "setting/LauncherSettings.kt"
trocar(ajustes, 'boolSetting("launcherFestivalEffects", true)', 'boolSetting("launcherFestivalEffects", false)')
trocar(ajustes, 'boolSetting("launcherSwapAnimEnabled", true)',
       'boolSetting("launcherSwapAnimEnabled", false)\n\n'
       '    val magnusQualidade = intSetting("magnusQualidade", 0, 0..2)')
trocar(ajustes, 'intSetting("launcherBackgroundOpacity", 80, 20..100)',
       'intSetting("launcherBackgroundOpacity", 100, 20..100)')

print("Magnus aplicado com sucesso.")
