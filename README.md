# 🎯 BoniClick — Auto Clicker para Android

Auto clicker com **mira flutuante**, **pausa entre cliques**, **tempo de aperto** (segurar), repetições e variação aleatória.
Feito em Java puro, sem bibliotecas externas.

## Funcionalidades
- Mira flutuante arrastável — clica exatamente no centro
- Painel flutuante: ▶ iniciar / ■ parar / ✕ fechar + contador de cliques
- Pausa entre cliques (ms), tempo de aperto até 60 s, repetições (0 = infinito)
- Variação aleatória na pausa
- Presets: Turbo, Normal, Segurar
- Não precisa da permissão "sobrepor a outros apps"

## Como gerar o APK (GitHub Actions)
1. Crie um repositório no GitHub e envie esta pasta.
2. Vá em **Actions → Build APK** e espere ficar verde ✅ (~3 min).
3. Abra a execução e baixe **BoniClick-apk** (vem num .zip com o `app-debug.apk`).

## Como instalar (Xiaomi / HyperOS)
1. Abra o APK e permita "instalar apps desconhecidos".
2. Se aparecer aviso do Play Protect → "Instalar mesmo assim".
3. Configurações → Acessibilidade → Apps baixados → **BoniClick** → ativar.
   - Se estiver bloqueado ("configuração restrita"): Configurações → Apps → BoniClick → ⋮ → **Permitir configurações restritas**, e tente de novo.
4. Em Apps → BoniClick → Economia de bateria → **Sem restrições** (senão o HyperOS mata o serviço).

## Estrutura
```
app/src/main/
├── AndroidManifest.xml
├── java/dev/bonifacio/autoclicker/
│   ├── MainActivity.java   # tela de configurações
│   ├── ClickService.java   # serviço de acessibilidade + overlay + cliques
│   ├── TargetView.java     # desenho da mira
│   └── Config.java         # salvar/carregar configurações
└── res/ (ícone, strings, config de acessibilidade)
```
