---
sidebar_position: 5
title: Perguntas Frequentes (FAQ)
---

# Perguntas Frequentes (FAQ)

### Por que meu NPC não dorme?

Provavelmente não há nenhuma cama registrada. Use o **Livro do Estalajadeiro** (Innkeeper's Ledger) — se a lista estiver vazia, a cama
nunca foi registrada. Colocar uma nova cama a registra imediatamente.

Verifique também se ela realmente reivindicou uma casa: um NPC sem casa não tem uma cama para onde voltar.

### Por que ela não come, com um baú cheio de comida bem ali?

O baú precisa pertencer a uma **casa reconhecida**. Baús ao ar livre e baús gerados pelo
próprio mundo são ignorados de propósito.

Use a **Lupa do Intendente** (Quartermaster's Glass): se a linha disser "no house" (sem casa), esse é o problema. Transforme o espaço ao redor
em uma casa válida.

### Ela ficou com raiva de um presente que achei que ela gostaria

Abra o painel e leia a lista de coisas **odiadas**. Cada NPC odeia até seis coisas diferentes, e a quantidade de opções de itens
é pequena o suficiente para que colisões de gosto entre NPCs sejam comuns.

### Por que tudo é tão lento?

Com a Fome cheia, um NPC começa a procurar comida quando está ocioso após cerca de 4,2 horas no jogo. Com 25 de Fome
(aproximadamente 10,4 horas), ele interrompe a tarefa para comer. Com 5 (cerca de 13,2 horas), para de trabalhar,
fica triste e chora. Fome não mata. Veja [Necessidades](./npcs/needs) para os limiares e as regras de alimentação.

### Os guardas dormem alguma vez?

Sim — durante o **dia**. Eles fazem a vigia noturna, então a rotina deles é invertida. A
energia deles cai como a de todos os outros e é recuperada na cama, apenas em um horário oposto.

### Os NPCs conseguem abrir portas?

Sim. Eles abrem ao passar e fecham atrás deles.

### Os NPCs sobrevivem à reinicialização do servidor?

Sim. Nomes, necessidades, relacionamentos, casas e empregos são todos mantidos salvos.

### Alguns NPCs somem quando eu volto. O que aconteceu?

Eles provavelmente morreram enquanto você estava fora — mobs hostis, dano de queda e outros danos do
motor podem matar um morador **fora da zona segura da vila**, e a Ceifadora arquiva o registro. Rode
`/simtale graveyard`: cada entrada agora mostra a causa da morte e tem botão de ressurreição. A
mensagem de entrada também diz quantos NPCs estão enterrados.

Dentro da fronteira da vila, NPCs do SimTale são protegidos de todo dano
(`villageSafeZoneEnabled`, padrão `true`).

Eles não são apagados silenciosamente. Se o cemitério estiver vazio e ainda faltar alguém, rode:

```text
/simtale respawnmissing
```

Isso lista os moradores salvos que estão sem entidade no mundo. Para recriar um:

```text
/simtale respawnmissing <nome>
```

O comando cria o NPC perto de você e remapeia relacionamentos, família e casa. Espere os chunks
próximos carregarem antes de usar: um NPC em chunk não carregado também pode parecer sumido. Se
o log do servidor disser `removed externally` ou `despawning due to lost marker`, foi uma remoção
externa, não uma morte — por isso o cemitério não mostra causa.

### Posso mudar a rapidez com que ficam com fome?

Sim. Edite `hungerDecayMultiplier` no `simtale-config.json` (padrão `1.0`; `10.0` chega à primeira
busca de comida em cerca de 25 minutos) e reinicie o servidor. Veja [Balanceamento](/admin/balancing).

### Como faço para os NPCs praticarem hobbies?

Você não precisa dar ordens. Apenas coloque blocos que contenham `leisure_fishing` (pesca), `leisure_mining` (mineração) ou `leisure_gardening` (jardinagem) no mapa. Se o NPC tiver aquele hobby e sua diversão estiver baixa, ele irá interagir com o bloco sozinho.

### Como eu crio uma vila? Preciso de um bloco central?

Não. Uma vila se forma automaticamente quando você constrói casas próximas umas das outras (até 64 blocos entre as camas). A vila se expande naturalmente conforme você constrói mais casas na mesma região.

### Como os NPCs têm filhos e como cuidar deles?

NPCs casados que moram juntos podem ter filhos. Os bebês precisam de cuidados, e você (ou os pais) podem carregá-los nos ombros ou nas costas enquanto realizam outras tarefas. Não há limite de carregar apenas uma por vez: é possível empilhar até dez crianças ao mesmo tempo, uma em cima da outra.

### Crianças podem dividir a cama com os pais (co-sleeping)?

Sim! Crianças pequenas (`TODDLER`) e crianças (`CHILD`) procuram automaticamente a cama de seus pais (`FamilyBonds.findParentBed`). Se o pai ou mãe já estiver dormindo nela, a criança deita junto no mesmo leito sem precisar de uma cama avulsa e sem expulsar ninguém.

### Crianças podem trabalhar ou ajudar nas tarefas?

Crianças não podem receber empregos formais de adultos (`MINER`, `FARMER`, etc.) e recusarão ferramentas de trabalho. No entanto, elas podem praticar hobbies livremente (como pescar ou jardinagem) para recuperar diversão, brincar perto da horta da família e simular ajuda doméstica.

### Como faço para colocar a criança de volta no chão?

A forma mais confiável é **agachar e pular ao mesmo tempo** — ela desce na hora, sem precisar mirar em nada. Você também pode agachar e clicar com o botão direito **em um bloco** (é obrigatório mirar em um bloco de verdade; clicar no ar não funciona), ou simplesmente digitar `/simtale putdown` no chat, que sempre funciona não importa para onde você esteja olhando.

### Um NPC morreu. Tem como trazê-lo de volta?

Sim. Quando a Ceifadora (Grim Reaper) aparecer para coletar a alma, interaja com ela durante o ritual segurando um <img src="/img/Ingredient_Voidheart.png" width="20" style={{verticalAlign: "middle"}} /> Coração do Vazio (`Ingredient_Voidheart`) para cancelar a coleta e reviver o NPC.
