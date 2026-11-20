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

## Entrega e diagnóstico

Cada notificação do Nubank fica cifrada na fila local até o endpoint responder
com sucesso. A versão 0.2 mostra a última tentativa, o status HTTP e a causa
resumida. **Tentar enviar agora** faz uma tentativa imediata, sem depender do
agendamento do Android.

- `202`: o servidor aceitou o evento; ele sai da fila, tenha sido conciliado ou
  separado para revisão.
- `401`/`403`: a chave foi recusada; o evento permanece até a configuração ser
  corrigida.
- `429`/`5xx` ou falha de rede: o evento permanece e recebe nova tentativa.
- `400`/`413`/`415`: o evento é incompatível de forma permanente, fica indicado
  no diagnóstico e não bloqueia as notificações seguintes.

Instalar uma atualização por cima da versão anterior preserva configuração e
fila quando a assinatura do APK é a mesma.

O build de laboratório usa a assinatura de depuração. Não publique nem troque
a chave de assinatura sem planejar a atualização no aparelho. O ADB continua
aceitando APKs não registrados; para distribuição futura, acompanhe a
[verificação de desenvolvedor Android](https://developer.android.com/developer-verification/guides?hl=pt-BR).

## Segurança

Veja [SECURITY.md](SECURITY.md) para relatar vulnerabilidades em privado.

## Licença

[Apache License 2.0](LICENSE).
