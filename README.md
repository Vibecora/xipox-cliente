# APK Xipox

Aplicativo Android mínimo para coletar notificações do Nubank e entregá-las ao
servidor Xipox. Não há SDK bancário, acessibilidade, leitura de tela ou
credencial embutida no APK.

## Compilar

Pré-requisitos: JDK 17, Android SDK Platform 36 e Build Tools 36.0.0.

```bash
./gradlew test assembleDebug
```

O artefato fica em `app/build/outputs/apk/debug/app-debug.apk`.

## Configurar no aparelho

1. Instale o APK por ADB ou pelo fluxo de instalação local do Android.
2. Em `https://nauta.ia.br/xipox`, gere uma chave para o aparelho.
3. No Xipox, informe o endpoint e a chave e toque em **Salvar configuração**.
4. Abra **Permissão do Android** e conceda acesso às notificações ao Xipox.
5. Crie uma cobrança de laboratório no painel e faça o pagamento de teste.

O build de laboratório usa a assinatura de depuração. Não publique nem troque
a chave de assinatura sem planejar a atualização no aparelho. O ADB continua
aceitando APKs não registrados; para distribuição futura, acompanhe a
[verificação de desenvolvedor Android](https://developer.android.com/developer-verification/guides?hl=pt-BR).
