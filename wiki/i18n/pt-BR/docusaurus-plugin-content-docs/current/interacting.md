---
sidebar_position: 4
title: Interagindo com NPCs
---

# Interagindo com NPCs

Aponte para um NPC e aperte **F**, ou clique com o botão direito. O painel de interação será aberto.

<div style={{textAlign: 'center'}}>
  <img src="/img/interacting_panel.png" alt="Painel de Interação do NPC" />
</div>

## O que o painel mostra

| Seção | Conteúdo |
|---|---|
| Cabeçalho | Nome, trabalho, humor e **Fase da Vida** (`BABY`, `TODDLER`, `CHILD`, `TEEN`, `ADULT`) |
| Necessidades | Fome e energia, codificadas por cor conforme a gravidade |
| Traços | Traços de personalidade |
| Identidade | Trabalho e hobby, como ícones de itens |
| Gostos | Vitrine de itens favoritos e odiados, como ícones interativos. Mais ícones são revelados conforme a afinidade cresce; o `+N` no fim da linha conta os que ainda estão ocultos |
| Família | Pais, cônjuges e filhos |
| Status | Relacionamento, amizade, afinidade ou **Vínculo Filial** (para seus filhos, mostrando níveis de carinho parental como Filho/Filha em vez de títulos românticos) |

As cores na barra de fome seguem os limites que a rotina realmente usa: verde em 70 ou mais,
amarelo abaixo de 70, laranja abaixo de 25, vermelho abaixo de 5. No nível 5, o NPC chora e abandona
todas as tarefas.

### Enquadramento Dinâmico de Câmera
Ao abrir o painel de interação, a câmera ajusta dinamicamente a distância, elevação e inclinação vertical com base na caixa de colisão real (bounding box) e escala do NPC. Isso garante que crianças pequenas fiquem perfeitamente centralizadas na tela, em vez da câmera mirar no ar vazio acima de suas cabeças.

## Ações

| Botão | O que ele faz |
|---|---|
| <img className="wiki-ui-icon" src="/img/ui-icons/chat.svg" alt="" aria-hidden="true" /> **Conversar (Chat)** | Aumenta a Amizade em 5 e a Afinidade em 5–10. Com a IA generativa ativada, o NPC escreve uma resposta. |
| <img className="wiki-ui-icon" src="/img/ui-icons/joke.svg" alt="" aria-hidden="true" /> **Contar piada (Joke)** | A reação depende do senso de humor. Inimigos não aceitam piadas; uma piada bem recebida pode animar um NPC triste ou irritado. O traço `ENGRAÇADO` (`FUNNY`) concede +15 de Afinidade. |
| <img className="wiki-ui-icon" src="/img/ui-icons/flirt-heart.svg" alt="" aria-hidden="true" /> **Flertar (Flirt)** | Exige uma relação positiva e não está disponível para crianças. Estranhos, inimigos e NPCs irritados rejeitam a paquera, e a relação piora. Se der certo, o NPC pode corar, mandar um beijo e soltar partículas de coração. |
| <img className="wiki-ui-icon" src="/img/ui-icons/gift.svg" alt="" aria-hidden="true" /> **Dar presente (Gift)** | Entrega o item que você está segurando. Veja [Presentes](#presentes) para saber como cada NPC reage. |
| <img className="wiki-ui-icon" src="/img/ui-icons/insult.svg" alt="" aria-hidden="true" /> **Insultar (Insult)** | Pode reduzir Confiança e Afinidade em até 30 pontos. O NPC se lembra do insulto; moradores muito ofendidos ou agressivos podem empurrar você. |
| **Dar bronca (Scold)** | Só funciona com seus filhos. Adolescentes ficam com raiva, adultos ficam entediados, e bebês e crianças pequenas ficam tristes. Repetir a bronca reduz Confiança e Afinidade. |
| **Carregar (Carry)** | Permite carregar bebês, crianças pequenas e crianças no colo ou nas costas. Para soltá-las, agache e clique com o botão direito em um bloco ou use `/simtale putdown`. |
| <img className="wiki-ui-icon" src="/img/ui-icons/profession.svg" alt="" aria-hidden="true" /> **Atribuir trabalho (Assign job)** | Atribui um emprego conforme a ferramenta que você está segurando, como uma enxada para fazendeiro. Crianças pequenas recusam trabalhos de adulto. |
| <img className="wiki-ui-icon" src="/img/ui-icons/follow.svg" alt="" aria-hidden="true" /> **Seguir / Parar de seguir** | Faz o NPC acompanhar você ou encerra o acompanhamento. Ele anda usando o pathfinding normal e para a cerca de 2,5 blocos. Fome e sono podem interromper a ação, que recomeça depois. O NPC sobe escadas e pequenos desníveis, mas não teleporta para telhados ou muros altos. Guardas sempre oferecem essa ação. |
| **Ver gravidez (View pregnancy)** | Abre o painel de gestação |
| **Inventário (Inventory)** | Abre o inventário dela |

Também dá para chamar o NPC mais próximo com `/simtale follow`. Use `/simtale follow stop` para parar todos os NPCs que estiverem seguindo você.

### Cumprimentos de Proximidade & Bate-papo Ambiente
- **Cumprimento ao se Aproximar**: Ao chegar perto de um NPC ($\le 4.5m$), ele se vira para você, sorri, acena com a mão e envia uma saudação no chat conforme o nível de relacionamento (Cônjuge/Amor, Amigo, Estranho ou Inimigo). Conta com proteção anti-spam por jogador (janela de 15s) para que entrar em uma praça cheia de moradores não dispare múltiplos diálogos simultâneos. Totalmente configurável via `/simtale proximity` e `simtale-config.json` (incluindo a opção de desativar as mensagens no chat mantendo os acenos amigáveis).
- **Balões de Pensamento e Emotes (Thought Bubbles)**: NPCs expressam sentimentos, rotinas e reações através de balões 3D animados flutuando ao lado da cabeça (mais de 36 ícones de emojis kawaii, como corações apaixonados, sono Zzz, pedidos de comida ou carinhas convencidas).
- **Conversas NPC-com-NPC**: Quando dois moradores se encontram durante suas rotinas diárias, eles param frente a frente e conversam turno-a-turno. Os assuntos são contextuais (fazendeiros conversam sobre a lavoura, NPCs exaustos comentam sobre cama/sono, famintos falam de comida, e inimigos trocam ofensas antes de se empurrarem). Os diálogos possuem intervalos equilibrados (cooldown de 40 a 60s pós-conversa) para evitar que fiquem aglomerados o dia todo, os moradores dão passeios amplos pelas ruas da vila (até 48 blocos) e respeitam o espaço pessoal uns dos outros (1,15m de separação). NPCs em plena caminhada não são interrompidos por convites distantes. O bate-papo é audível no chat em um raio de até 4 blocos.

<p align="center">
  <img src="/img/player_interacting_children.png" width="49%" alt="Jogador interagindo com crianças" />
  <img src="/img/children_playing.png" width="49%" alt="Crianças interagindo e brincando juntas" />
</p>


## Presentes

O que ela acha de um presente depende, nesta ordem:

1. **Está na lista de favoritos?** Grande ganho (+30 afinidade).
2. **Está na lista de odiados?** Grande perda (-25 afinidade).
3. **Tem relação com o hobby?** Ganho sólido (+22 afinidade) — abaixo de um favorito explícito, acima de qualquer coisa genérica.
4. **É lixo?** (terra, areia, pedra, teia de aranha, ossos, veneno, sucata) Perda (-20 afinidade).
5. **Personalidade**: O traço `GANANCIOSO` (`GREEDY`) valoriza mais (+25 afinidade); o `PARANOICO` (`PARANOID`) reage mal (-10 afinidade).
6. **Qualquer outra coisa**: pequeno ganho por educação (+15 afinidade).

### Comida é um caso especial

Se a fome dela estiver em 70 ou menos e o presente for comestível, ela o comerá na mesma hora em vez de guardá-lo. Isso restaura a fome e a saúde, cancela o estado de passar fome, e altera sua diversão com base no gosto pessoal dela.

Acima de 70 de fome, a comida volta a ser tratada como um presente comum.

### O Item Bebê

<div style={{textAlign: 'center'}}>
  <img src="/img/baby_care.png" alt="O Item Bebê" />
</div>

O <img src="/img/Baby.png" width="24" align="absmiddle"/> **Bebê** é inicialmente um item. Após algum tempo, ele se transformará e nascerá como um NPC criança. (Só não esqueça ele dentro de um baú, a menos que você queira uma criança muito confusa nascendo no seu estoque!)

## Casamento

Para pedir um NPC em casamento, você deve dar de presente uma **Aliança de Casamento** (Wedding Ring). (Um Anel para a todos governar... não, espera, franquia errada).
O pedido só será aceito se o relacionamento de vocês tiver pelo menos **80 de Romance** e **70 de Amizade**. Se aceito, o NPC se tornará seu cônjuge.

![Aliança de Casamento](/img/WeddingRing.png)

## Conversando com IA

O mod pode rotear as conversas através de uma Inteligência Artificial generativa para que as respostas sejam escritas em tempo real, em vez de serem escolhidas de uma lista. Isso deve ser ativado nas configurações do servidor — veja
[IA Gerativa](/admin/generative-ai).

:::note Apenas pelo painel
Atualmente, as respostas por IA funcionam apenas através do painel de interação. Digitar no chat normal do jogo sempre trará as respostas baseadas em roteiros predefinidos, mesmo com a IA ativada.
:::
