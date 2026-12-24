# Como Usar (guia simples, sem precisar programar)

Este guia é para quem só quer usar o programa para gerar a imagem do top
cut, sem mexer com código, terminal ou nada técnico.

## Baixando o programa

Abra a página de
[Releases](https://github.com/GabrielCalazansdm/offline-image-generator/releases)
e, na seção "Assets" do release mais recente, baixe o arquivo
**`VGC-Topcut-<versão>-windows-x64.zip`**.

1. Clique com o botão direito no `.zip` e escolha **"Extrair tudo"**.
2. Guarde a pasta extraída num lugar seu, como a Área de Trabalho ou
   Documentos. **Não** coloque em `C:\Arquivos de Programas`: o programa
   salva as imagens dos Pokémon dentro da própria pasta.
3. Abra a pasta e dê **dois cliques** em **`VGC-Topcut.exe`**.

Não precisa instalar o Java nem o Tesseract: o programa já vem com tudo,
inclusive a leitura de fotos/prints das standings.

> Na primeira vez, o Windows pode mostrar o aviso "O Windows protegeu o
> computador". Clique em **"Mais informações"** e depois em
> **"Executar assim mesmo"**.

<details>
<summary>Usa Mac ou Linux? Use o arquivo .jar</summary>

Baixe o `vgc-topcut-<versão>.jar` no mesmo release. Ele precisa do
**Java 21 ou mais novo**: instale, por exemplo, o
[Temurin 21](https://adoptium.net/pt-BR/temurin/releases/?version=21).
Depois dê dois cliques no `.jar` ou, no terminal, rode
`java -jar vgc-topcut-<versão>.jar`.

Para ler standings de foto/print com o `.jar`, instale também o
[Tesseract](https://github.com/tesseract-ocr/tesseract).
</details>

## Como é a janela

- **À esquerda**, os campos, em três grupos:
  - **Sources**: a pasta dos PDFs e o arquivo de standings.
  - **Tournament**: os dados do torneio.
  - **Output**: onde salvar a imagem, logo, resolução e fundo transparente.
- **No meio**, a tabela de standings e, ao lado, a prévia da imagem.
- **No topo**, os dois botões principais, **"1. Load Standings"** e
  **"2. Generate Image"**, o menu **"More"** e o botão ☀/☾, que troca entre
  tema escuro e claro.

Para escolher um arquivo ou pasta, clique no **"…"** dentro do campo.

## Como gerar a imagem do top cut

1. **Pasta dos PDFs** (*Team PDFs folder*): escolha a pasta com os PDFs de
   "Team List (For Opponents)" dos jogadores, um PDF por jogador.
2. **Standings**: escolha o arquivo `.tdf` do torneio, uma foto/print de
   tela das standings, ou um `.json` salvo antes.
3. Clique em **"1. Load Standings"**.
4. Confira a tabela. A ordem das linhas é a colocação final.
   - Linhas em **vermelho** estão sem nome ou sem resultado: corrija antes
     de gerar.
   - Dê **dois cliques** numa célula para editar.
   - Use **↑ ↓** para mudar a ordem e **+ −** para adicionar ou remover
     jogadores.
5. Confira os dados do torneio em **Tournament**: nome, formato
   (ex.: "VGC 2026 - Regulation M-B"), data (já vem com a data de hoje),
   tipo de torneio e divisão (Júnior, Sênior ou Master).
6. Clique em **"2. Generate Image"**. A imagem aparece na prévia; dê dois
   cliques nela para abrir em tamanho real.
7. Para abrir a pasta onde a imagem foi salva, use **More → Open Output
   Folder**.

## Salvar e continuar depois

Em **More → Save Session (JSON)…** você salva tudo: os campos e a tabela.
Depois, abra com **More → Open Session (JSON)…** e continue de onde parou.

Se você usar um arquivo `.json` como standings, o **"Load Standings"**
também preenche nome, formato, data e tipo do torneio que estiverem nele.

## Dica

Na primeira vez, use **More → Prefetch All Sprites…** antes de gerar a
primeira imagem. Isso baixa de uma vez todas as imagens de Pokémon e itens
(demora alguns minutos), e depois o programa funciona mais rápido e sem
internet.

## Créditos

Este projeto é uma reimplementação inspirada no gerador original de top cut
para VGC disponível em [generator.joaoabel.pt](https://generator.joaoabel.pt/)
([repositório original](https://github.com/joaomlsantos/vgc-topcut-image-generator)),
criado por **@Pocket_Rotom** e **@ProjectHawke**. Muito obrigado a eles pela
ideia e design originais.
