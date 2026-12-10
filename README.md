# Xipox cliente

Cliente Android do Xipox: confirma pagamentos Pix sem integração bancária.

A ideia cabe numa frase: o celular que recebe o Pix já mostra uma notificação
do banco; este app captura essa notificação, guarda cifrada e a entrega por
HTTPS a um servidor, que reconhece o valor e dá baixa na cobrança
correspondente. Não há SDK bancário, API de banco, acessibilidade, leitura de
tela nem credencial embutida.

O código está aberto para ser escrutinado. Tudo o que sai do aparelho, e tudo o
que o servidor precisa fazer com isso, pode ser lido aqui. O contrato completo
está em [PROTOCOLO.md](PROTOCOLO.md).

## O que o app faz

1. **Escuta notificações** pelo `NotificationListenerService` do Android, com
   permissão concedida pela pessoa. Só entram as notificações dos pacotes
   listados em
   [`BankNotificationSource.kt`](app/src/main/java/br/ia/nauta/xipox/BankNotificationSource.kt)
   (hoje, Nubank e PagBank). As de qualquer outro app são ignoradas antes de
   qualquer leitura.
2. **Monta um evento** com o pacote de origem, o título e os textos da
   notificação e os horários, e calcula um identificador determinístico
   (SHA-256) para que a mesma notificação nunca conte duas vezes.
3. **Guarda na fila local**, cifrada com AES-GCM por uma chave do Android
   Keystore que nunca sai do aparelho. A fila guarda no máximo 500 eventos.
4. **Entrega ao servidor configurado** por `POST` HTTPS com uma chave do
   coletor. O evento só sai da fila quando o servidor confirma ou o recusa de
   forma definitiva.

5. **Manda um sinal de vida** (desde 0.3.0) a cada 15 min, no boot e depois
   de atualizar: hora do aparelho, leitor de notificações, bateria, rede e
   fila. Sem conteúdo de notificação. Detalhes em
   [PROTOCOLO.md](PROTOCOLO.md#sinal-de-vida-desde-030).

O app não abre o banco, não lê senhas, não toca em saldo e não movimenta
dinheiro. O que ele vê é o que aparece na tela de notificações.

## O que o servidor faz

O servidor não faz parte deste repositório, mas o comportamento dele decorre do
contrato:

- autentica a chave do coletor;
- descarta eventos repetidos pelo `eventId`;
- reconhece, pelo pacote de origem e pelo texto, se a notificação é um Pix
  recebido, e extrai o valor;
- procura uma cobrança pendente com esse valor exato na conta daquele banco e a
  marca como paga;
- responde ao app se reconheceu e se conciliou.

Reproduzir a ideia exige só isso: um endpoint HTTPS que aceite o JSON descrito
em [PROTOCOLO.md](PROTOCOLO.md) e cobranças com valores que não se confundam.

## Compilar

Pré-requisitos: JDK 17, Android SDK Platform 36 e Build Tools 36.0.0.

```bash
./gradlew test assembleDebug
```

O artefato fica em `app/build/outputs/apk/debug/app-debug.apk`.

## Configurar no aparelho

1. Instale o APK por ADB ou pelo fluxo de instalação local do Android.
2. No servidor Xipox que você usa, gere uma chave de coletor para o aparelho.
3. No app, informe o endereço do servidor e a chave e toque em
   **Salvar configuração**. O endereço precisa ser HTTPS.
4. Abra **Permissão do Android** e conceda acesso às notificações.
5. Crie uma cobrança de teste no servidor e pague por Pix.

O endereço vem preenchido com o servidor de referência, mantido pela Vibecora,
e pode ser trocado por qualquer outro.

Para preparar o aparelho, manter e trocar, e registrar o estado de cada um,
veja [docs/operacao.md](docs/operacao.md).

## Entrega e diagnóstico

A tela mostra a última tentativa, o status HTTP e a causa resumida.
**Tentar enviar agora** faz uma tentativa imediata, sem esperar o agendamento
do Android. A última linha mostra o último sinal de vida e se o servidor achou
o relógio do aparelho certo.

| Resposta | O que o app faz |
| --- | --- |
| `2xx` | Tira o evento da fila, tenha ele sido conciliado ou separado para revisão. |
| `401`/`403` | Mantém o evento e pede uma nova chave. |
| `400`/`413`/`415` | Tira o evento da fila e registra a rejeição, para não travar os seguintes. |
| Outro status ou falha de rede | Mantém o evento e tenta de novo, com espera crescente a partir de 30 s. |

## Decisões que ainda carregam a origem

- O ID do pacote é `br.ia.nauta.xipox`. Trocá-lo faria o Android tratar o app
  como outro, sem a configuração nem a fila do aparelho que já está em uso.
- O endereço padrão aponta para o servidor de referência.
- Os bancos aceitos ficam fixos no código. Acrescentar um banco é mudar
  `BankNotificationSource.kt` e ensinar o servidor a ler o texto da
  notificação dele.

A intenção é abstrair essas decisões com o tempo.

## Assinatura

O build de laboratório usa a assinatura de depuração. Uma atualização só
preserva configuração e fila se for assinada pela mesma chave da versão
instalada. O ADB continua aceitando APKs não registrados; para distribuição
futura, acompanhe a
[verificação de desenvolvedor Android](https://developer.android.com/developer-verification/guides?hl=pt-BR).

## Segurança

Veja [SECURITY.md](SECURITY.md) para relatar vulnerabilidades em privado.

## Licença

[Apache License 2.0](LICENSE).
