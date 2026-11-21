# Protocolo do coletor Xipox

Este documento descreve, a partir do código deste repositório, tudo o que o app
envia e o que ele espera de volta. Um servidor que siga este contrato funciona
com o app sem nenhuma mudança.

Versão do esquema: `1` (campo `schemaVersion`).

## Requisição

```
POST <endereço configurado no app>
Authorization: Bearer <chave do coletor>
Content-Type: application/json; charset=utf-8
User-Agent: Xipox-Android/0.2
```

- **Endereço:** qualquer URL `https://` com host e sem usuário ou senha
  embutidos. O app recusa HTTP em claro nas configurações e na rede
  (`network_security_config.xml`).
- **Chave do coletor:** texto que começa com `xipox_collector_` e tem pelo
  menos 32 caracteres. Quem gera a chave é o servidor; o app só a guarda,
  cifrada.
- **Tempo limite:** 10 s para conectar e 15 s para ler a resposta.
- **Um evento por requisição**, na ordem em que as notificações chegaram.

## Corpo

```json
{
  "schemaVersion": 1,
  "eventId": "kH3p…",
  "sourcePackage": "com.nu.production",
  "notificationKey": "0|com.nu.production|1234|null|10123",
  "postedAt": 1795212351115,
  "capturedAt": 1795212351190,
  "title": "Transferência recebida",
  "text": "Você recebeu R$ 12,34 de …",
  "bigText": "…"
}
```

| Campo | Tipo | Origem no Android | Limite |
| --- | --- | --- | --- |
| `schemaVersion` | inteiro | constante do app | — |
| `eventId` | texto | ver abaixo | 43 caracteres |
| `sourcePackage` | texto | `StatusBarNotification.packageName` | — |
| `notificationKey` | texto | `StatusBarNotification.key` | 256 caracteres |
| `postedAt` | inteiro (ms desde 1970, UTC) | `StatusBarNotification.postTime` | — |
| `capturedAt` | inteiro (ms desde 1970, UTC) | relógio do aparelho na captura | — |
| `title` | texto, opcional | `Notification.EXTRA_TITLE` | 200 caracteres |
| `text` | texto, opcional | `Notification.EXTRA_TEXT` | 1.200 caracteres |
| `bigText` | texto, opcional | `Notification.EXTRA_BIG_TEXT` | 2.400 caracteres |

Campos ausentes na notificação não aparecem no JSON. O exemplo acima é
ilustrativo: o texto real é o que o banco escreve na notificação.

### Pacotes aceitos

Só estes pacotes geram eventos
([`BankNotificationSource.kt`](app/src/main/java/br/ia/nauta/xipox/BankNotificationSource.kt)):

| Banco | Pacote |
| --- | --- |
| Nubank | `com.nu.production` |
| PagBank | `br.com.uol.ps.myaccount` |

O servidor deve recusar qualquer outro `sourcePackage`.

### Identidade do evento

`eventId` é o SHA-256 destes seis valores, unidos pelo caractere NUL
(`\u0000`) e codificados em UTF-8, com o resultado em Base64 URL-safe e sem
`=`:

```
sourcePackage, notificationKey, postedAt (decimal), title, text, bigText
```

Campos ausentes entram como texto vazio. A mesma notificação gera sempre o
mesmo `eventId`, mesmo que seja capturada de novo ou reenviada depois de uma
falha. O servidor deve tratar um `eventId` repetido como o mesmo evento e
responder como da primeira vez.

## Resposta

O app decide pelo status HTTP e lê o corpo só para mostrar o diagnóstico.

| Status | Efeito no app |
| --- | --- |
| `200`–`299` | Evento confirmado: sai da fila. |
| `400`, `413`, `415` | Evento rejeitado de forma definitiva: sai da fila e a rejeição aparece na tela. |
| `401`, `403` | Chave recusada: o evento fica e o envio para até a pessoa salvar outra chave. |
| Qualquer outro, ou sem resposta | O evento fica e o Android agenda nova tentativa (espera exponencial a partir de 30 s). |

Corpo opcional, em JSON, até 4 KB lidos:

- em `2xx`: `recognition` e `reconciliation`, textos que o app mostra lado a
  lado;
- nos demais: `error`, texto que o app mostra como causa.

### Valores do servidor de referência

O app aceita qualquer texto nesses campos. O servidor de referência usa:

| Campo | Valores |
| --- | --- |
| `recognition` | `recognized` (a notificação é um Pix recebido e o valor foi lido), `unrecognized` |
| `reconciliation` | `matched` (cobrança quitada), `unmatched` (nenhuma cobrança com esse valor), `ambiguous` (mais de uma candidata; nenhuma é quitada), `raced` (a cobrança já tinha sido quitada), `unrecognized` |
| `error` | `unauthorized`, `rate-limit`, `json-required`, `body-too-large`, `invalid-json`, `invalid-event`, `unsupported-schema`, `source-not-allowed`, `internal` |

Na conciliação, o servidor de referência considera só a conta que recebeu (o
banco de origem), o valor exato e uma janela de tempo. O nome de quem pagou
nunca participa da decisão.

## Garantias do lado do aparelho

- A fila fica num banco SQLite privado do app, com cada evento cifrado por
  AES-GCM. A chave é do Android Keystore e não pode ser exportada.
- A chave do coletor também é guardada cifrada pela mesma chave.
- O app não faz backup dos próprios dados (`allowBackup="false"`).
- A fila guarda no máximo 500 eventos; acima disso os mais antigos saem.
- Um evento que não pode ser decifrado (por exemplo, depois de uma troca da
  chave do Keystore) é descartado.
- Depois de reiniciar o aparelho ou atualizar o app, o envio é reagendado se
  houver eventos na fila.
