# Como Usar (guia simples, sem precisar programar)

Este guia é para quem só quer usar o programa para gerar a imagem do top
cut, sem mexer com código, terminal ou nada técnico.

> Você vai precisar do arquivo `vgc-topcut-<versão>.jar` já pronto. Baixe a
> versão mais recente na página de
> [Releases](https://github.com/GabrielCalazansdm/offline-image-generator/releases)
> do repositório (o arquivo `.jar` fica na seção "Assets" do release mais
> recente).

## O que você precisa ter instalado

Antes de tudo, você precisa ter o **Java** instalado no computador (é um
programa gratuito, parecido com instalar qualquer outro app).

1. Acesse: https://www.java.com/pt-BR/download/
2. Clique no botão de download e instale como qualquer programa (só ir
   clicando em "Avançar"/"Próximo" até terminar).

Se você já tiver o Java instalado, pode pular esse passo.

> Só é necessário instalar mais alguma coisa (o **Tesseract**) se você for
> gerar as standings a partir de uma **foto ou print de tela**, em vez de um
> arquivo `.tdf` do torneio. Se for usar o arquivo `.tdf`, pode ignorar isso.
> Nesse caso, baixe em https://github.com/tesseract-ocr/tesseract e instale
> normalmente, também clicando em "Avançar" até o fim.

## Como abrir o programa

1. Encontre o arquivo chamado algo como `vgc-topcut.jar` (a extensão do
   arquivo é `.jar`).
2. Dê **dois cliques** nele, como você faria para abrir qualquer programa.
3. Uma janela do programa deve abrir na tela.

Se dois cliques não abrirem nada (às vezes o Windows não sabe abrir arquivos
`.jar` sozinho), clique com o **botão direito** no arquivo, escolha
**"Abrir com"** e selecione **Java**.

## Como gerar a imagem do top cut

Depois que a janela do programa abrir:

1. **Escolha a pasta dos PDFs**: clique no botão para selecionar a pasta que
   tem os PDFs de "Team List (For Opponents)" dos jogadores (um PDF por
   jogador).
2. **Escolha o arquivo de standings**: clique no botão para selecionar o
   arquivo `.tdf` do torneio, ou uma foto/print de tela das standings.
3. Clique em **"Load Standings"** para carregar as informações.
4. Confira a tabela que aparece com os nomes e colocação dos jogadores.
   Se algum nome estiver errado (o programa pode errar ao ler fotos), você
   pode corrigir clicando na linha e editando o texto. Também dá para
   reordenar, adicionar ou remover jogadores nessa tabela.
5. Preencha as informações do torneio nos campos indicados:
   - Nome do torneio
   - Formato (ex.: "VGC 2026 - Regulation M-B")
   - Data
   - Tipo de torneio
   - Divisão (Júnior, Sênior ou Master)
6. Clique em **"Generate Image"** para criar a imagem.
7. Clique em **"Open Output Folder"** para abrir a pasta onde a imagem foi
   salva e ver o resultado.

## Dica

Se for a primeira vez usando o programa, clique em **"Prefetch All
Sprites"** antes de gerar sua primeira imagem. Isso baixa, de uma vez só,
todas as imagens de Pokémon e itens que o programa usa, para que as
próximas vezes funcionem mais rápido e sem precisar de internet.

## Créditos

Este projeto é uma reimplementação inspirada no gerador original de top cut
para VGC disponível em [generator.joaoabel.pt](https://generator.joaoabel.pt/)
([repositório original](https://github.com/joaomlsantos/vgc-topcut-image-generator)),
criado por **@Pocket_Rotom** e **@ProjectHawke**. Muito obrigado a eles pela
ideia e design originais.
