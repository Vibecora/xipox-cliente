# Operação de um aparelho coletor

Guia para instalar, manter e trocar o celular que roda o Xipox, e um modelo de
ficha para registrar o estado de cada aparelho e de cada conta recebedora.

A ficha preenchida de uma instalação **não** vai para este repositório: ela diz
quais aparelhos, redes e contas recebem os Pix. Guarde-a num lugar privado.

## Princípios

- **O aparelho é um observador, não uma autoridade.** Ele relata o que o banco
  notificou; quem decide se uma cobrança foi paga é o servidor. Um aparelho
  pode falhar, e o desenho conta com isso.
- **Dois aparelhos, em redes diferentes, quando der.** Um no Wi-Fi e outro na
  rede móvel, por exemplo. Cada um tem a sua chave de coletor.
- **Aparelho dedicado e substituível.** Sem uso pessoal, com o mínimo de apps.
  Bateria estufada ou sistema sem atualização de segurança se troca, não se
  remenda.
- **O que não fazemos:** root, depuração USB ligada de forma permanente,
  controle de energia por USB, reinício periódico programado e automação do app
  do banco. Cada um aumenta a superfície de ataque ou pede um novo login no
  banco.

## Instalação

### Android

1. Atualize o sistema e anote a versão do Android e do patch de segurança.
2. Ponha bloqueio de tela com senha.
3. Remova ou desative os apps que não serão usados e não entre com uma conta
   pessoal além do necessário.
4. Deixe **Usar horário fornecido pela rede** ligado e o fuso de Brasília
   (GMT-03:00). Um relógio fora de hora faz o aviso cair fora da janela da
   cobrança.
5. Instale o APK do Xipox (veja o [README](../README.md#configurar-no-aparelho))
   e desligue a depuração USB logo depois.
6. Conceda **Acesso a notificações** só ao Xipox.
7. Tire o Xipox e o app do banco da otimização de bateria (**Sem restrições**
   ou **Não otimizar**, conforme o fabricante) e permita que iniciem sozinhos.

### App do banco

1. Entre na conta recebedora e ligue as notificações de Pix recebido, sem
   silenciar o canal.
2. **Nubank: só o último aparelho usado.** O app do Nubank publica o aviso de
   Pix recebido só no celular em que ele foi aberto por último (verificado
   em dezembro de 2026 com dois aparelhos, um Pix para cada lado). É uma
   troca: o celular que perde a vez recebe do Nubank o aviso "Outro aparelho
   acessou sua conta". Por isso:
   - deixe o app do Nubank aberto por último no aparelho principal;
   - não abra a conta recebedora em outro celular, nem no reserva, nem num
     pessoal; se abrir, abra de novo no principal logo depois;
   - para o Nubank, o reserva é reserva fria: só passa a receber avisos
     depois que o app for aberto nele;
   - registre na ficha em qual aparelho o app foi aberto por último.

   O PagBank avisa todos os aparelhos em que a conta está aberta.
3. Não use o app do banco do aparelho coletor para pagar nada.

### Conta recebedora

O Xipox não movimenta dinheiro, mas o celular coletor tem o app do banco
logado. Se possível:

- use uma conta só para receber, sem crédito pré-aprovado;
- mantenha o saldo baixo, transferindo o recebido para outra conta;
- baixe os limites de Pix e transferência de saída ao mínimo que o banco
  permitir.

### Conferência

1. Gere uma cobrança de laboratório de centavos no painel e pague por Pix.
2. Confira no painel qual aparelho relatou o aviso e se **Aviso no celular** e
   **Recebido pelo Xipox** ficaram a segundos um do outro.
3. Com dois aparelhos, repita com cada um deles fora do ar (Wi-Fi desligado,
   por exemplo) e confira que o outro concilia.

## Manutenção

- Uma vez por dia, um Pix de laboratório de centavos em cada conta mostra que
  a cadeia inteira funciona, mesmo sem venda.
- Depois de reiniciar o aparelho, confira que o acesso a notificações continua
  concedido e faça um Pix de laboratório.
- Anote na ficha cada atualização do Android, do app do banco ou do Xipox.

## Troca e descarte

1. Revogue a chave do aparelho no painel do servidor.
2. Saia do app do banco e, se o banco permitir, remova o aparelho da lista de
   dispositivos autorizados.
3. Desinstale o Xipox e restaure o aparelho para as configurações de fábrica.
4. Registre a troca na ficha.

## Modelo da ficha

Copie as tabelas para o seu lugar privado e preencha uma coluna por aparelho e
por conta.

### Aparelhos

| Campo | Aparelho 1 | Aparelho 2 |
| --- | --- | --- |
| Modelo | | |
| Função (principal ou reserva) | | |
| Versão do Android e patch de segurança | | |
| Versão do Xipox | | |
| Rede (Wi-Fi, rede móvel) | | |
| Hora pela rede ligada | | |
| Bloqueio de tela | | |
| Depuração USB desligada | | |
| Acesso a notificações só para o Xipox | | |
| Xipox fora da otimização de bateria | | |
| App do banco fora da otimização de bateria | | |
| Contas acompanhadas e versão de cada app de banco | | |
| Último aparelho em que cada app de banco foi aberto | | |
| Carregamento (limite de carga, carregador) | | |
| Estado da bateria | | |
| Apps além do Xipox e dos bancos | | |
| Conferido em | | |

### Contas recebedoras

| Campo | Conta 1 | Conta 2 |
| --- | --- | --- |
| Banco e tipo de conta | | |
| Uso exclusivo para receber | | |
| Crédito pré-aprovado desligado | | |
| Limite de Pix de saída | | |
| Rotina para manter o saldo baixo | | |
| Celulares com o app desta conta | | |
| Notificação de Pix recebido ligada em cada aparelho | | |
| Conferido em | | |

### Registro de manutenção

| Data | Aparelho ou conta | O que mudou | Conferência feita |
| --- | --- | --- | --- |
| | | | |
