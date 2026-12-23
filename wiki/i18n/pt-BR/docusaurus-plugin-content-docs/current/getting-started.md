---
sidebar_position: 3
title: Começando
---

# Começando

O caminho mais curto entre "Instalei o mod" e "Tenho uma vila viva". 

## 1. Traga um NPC

Você precisa convidar um residente para iniciar sua vila. Faça (craft) um <img src="/img/ImmigrationContract.png" width="24" align="absmiddle"/> **Contrato de Imigração** (Immigration Contract) em uma bancada Fieldcraft usando:
- 1x <img src="/img/Deco_Scroll.png" width="24" align="absmiddle"/> Pergaminho Antigo (`Deco_Scroll`)
- 1x <img src="/img/Deco_Inkwell.png" width="24" align="absmiddle"/> Tinteiro (`Deco_Inkwell`)
- 1x <img src="/img/Ingredient_Leather_Light.png" width="24" align="absmiddle"/> Couro Leve (`Ingredient_Leather_Light`)

Use o contrato para convidar um novo morador. O primeiro pode chegar sem casa.
Depois, cada convite precisa de uma cama livre em uma casa válida a até 64 blocos na horizontal,
depois de descontar as vagas necessárias para os moradores próximos que ainda não têm cama.
Não existe um ciclo diário de imigração. Administradores podem definir `immigrationServerLimit`
em `simtale-config.json`; com `0`, a capacidade depende da moradia.

O NPC gerado recebe um dos **800 modelos visuais distintos** e é instanciado com propriedades aleatórias para nome, matriz de personalidade, traços comportamentais, ocupação, hobbies e preferências alimentares.

## 2. Construa uma casa

Um NPC sem casa vaga sem rumo e nunca dorme direito. O mínimo que conta como uma casa:

- paredes e um teto fechando o espaço
- uma **porta** <img src="/img/furniture/doors/Furniture_Ancient_Door.png" width="22" align="absmiddle" title="Ancient Door" /> <img src="/img/furniture/doors/Furniture_Ancient_Trapdoor.png" width="22" align="absmiddle" title="Ancient Trapdoor" /> <img src="/img/furniture/doors/Furniture_Crude_Door.png" width="22" align="absmiddle" title="Crude Door" />  (47 variants)
  <details>
    <summary>Ver todas as portas e alçapões (47)</summary>
    <div className="furniture-gallery">
      <img src="/img/furniture/doors/Furniture_Ancient_Door.png" title="Ancient Door" alt="Ancient Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Ancient_Trapdoor.png" title="Ancient Trapdoor" alt="Ancient Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Crude_Door.png" title="Crude Door" alt="Crude Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Crude_Trapdoor.png" title="Crude Trapdoor" alt="Crude Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Desert_Door.png" title="Desert Door" alt="Desert Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Desert_Trapdoor.png" title="Desert Trapdoor" alt="Desert Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Dungeon_Air_Door_Large.png" title="Dungeon Air Door Large" alt="Dungeon Air Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Feran_Door.png" title="Feran Door" alt="Feran Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Feran_Trapdoor.png" title="Feran Trapdoor" alt="Feran Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Frozen_Castle_Door.png" title="Frozen Castle Door" alt="Frozen Castle Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Frozen_Castle_Trapdoor.png" title="Frozen Castle Trapdoor" alt="Frozen Castle Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Grand_Wizard_Medium_Door.png" title="Grand Wizard Medium Door" alt="Grand Wizard Medium Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Human_Ruins_Door.png" title="Human Ruins Door" alt="Human Ruins Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Human_Ruins_Door_Large.png" title="Human Ruins Door Large" alt="Human Ruins Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Human_Ruins_Door_Medium.png" title="Human Ruins Door Medium" alt="Human Ruins Door Medium" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Human_Ruins_Trapdoor.png" title="Human Ruins Trapdoor" alt="Human Ruins Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Jungle_Door.png" title="Jungle Door" alt="Jungle Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Jungle_Trapdoor.png" title="Jungle Trapdoor" alt="Jungle Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Kweebec_Door.png" title="Kweebec Door" alt="Kweebec Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Kweebec_Trapdoor.png" title="Kweebec Trapdoor" alt="Kweebec Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Lumberjack_Door.png" title="Lumberjack Door" alt="Lumberjack Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Lumberjack_Trapdoor.png" title="Lumberjack Trapdoor" alt="Lumberjack Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Royal_Magic_Medium_Door.png" title="Royal Magic Medium Door" alt="Royal Magic Medium Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Scarak_Hive_Door_Large.png" title="Scarak Hive Door Large" alt="Scarak Hive Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Scarak_Hive_Door_Medium.png" title="Scarak Hive Door Medium" alt="Scarak Hive Door Medium" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Tavern_Door.png" title="Tavern Door" alt="Tavern Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Tavern_Trapdoor.png" title="Tavern Trapdoor" alt="Tavern Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Dark_Door.png" title="Temple Dark Door" alt="Temple Dark Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Dark_Door_Large.png" title="Temple Dark Door Large" alt="Temple Dark Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Dark_Door_Medium.png" title="Temple Dark Door Medium" alt="Temple Dark Door Medium" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Dark_Trapdoor.png" title="Temple Dark Trapdoor" alt="Temple Dark Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Earth_Door.png" title="Temple Earth Door" alt="Temple Earth Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Emerald_Door.png" title="Temple Emerald Door" alt="Temple Emerald Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Emerald_Door_Medium.png" title="Temple Emerald Door Medium" alt="Temple Emerald Door Medium" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Emerald_Trapdoor.png" title="Temple Emerald Trapdoor" alt="Temple Emerald Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Light_Door.png" title="Temple Light Door" alt="Temple Light Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Light_Door_Large.png" title="Temple Light Door Large" alt="Temple Light Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Light_Door_Medilum.png" title="Temple Light Door Medilum" alt="Temple Light Door Medilum" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Light_Trapdoor.png" title="Temple Light Trapdoor" alt="Temple Light Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Scarak_Door_Large.png" title="Temple Scarak Door Large" alt="Temple Scarak Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Scarak_Door_Medium.png" title="Temple Scarak Door Medium" alt="Temple Scarak Door Medium" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Wind_Door.png" title="Temple Wind Door" alt="Temple Wind Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Wind_Door_Large.png" title="Temple Wind Door Large" alt="Temple Wind Door Large" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Wind_Door_Medium.png" title="Temple Wind Door Medium" alt="Temple Wind Door Medium" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Temple_Wind_Trapdoor.png" title="Temple Wind Trapdoor" alt="Temple Wind Trapdoor" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Village_Door.png" title="Village Door" alt="Village Door" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/doors/Furniture_Village_Trapdoor.png" title="Village Trapdoor" alt="Village Trapdoor" className="furniture-icon" loading="lazy" />
    </div>
  </details>
- uma **fonte de luz** <img src="/img/furniture/lights/Bench_Campfire.png" width="22" align="absmiddle" title="Bench Campfire" /> <img src="/img/furniture/lights/Campfire_New1.png" width="22" align="absmiddle" title="Campfire New1" /> <img src="/img/furniture/lights/Campfire_New2.png" width="22" align="absmiddle" title="Campfire New2" />  (44 variants)
  <details>
    <summary>Ver todas as fontes de luz (44)</summary>
    <div className="furniture-gallery">
      <img src="/img/furniture/lights/Bench_Campfire.png" title="Bench Campfire" alt="Bench Campfire" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Campfire_New1.png" title="Campfire New1" alt="Campfire New1" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Campfire_New2.png" title="Campfire New2" alt="Campfire New2" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Campfire_New_Cartoon.png" title="Campfire New Cartoon" alt="Campfire New Cartoon" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Deco_Campfire.png" title="Deco Campfire" alt="Deco Campfire" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Deco_Campfire_Off.png" title="Deco Campfire Off" alt="Deco Campfire Off" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Deco_Lantern.png" title="Deco Lantern" alt="Deco Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Ancient_Candle.png" title="Ancient Candle" alt="Ancient Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Ancient_Torch.png" title="Ancient Torch" alt="Ancient Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Crude_Candle.png" title="Crude Candle" alt="Crude Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Crude_Torch.png" title="Crude Torch" alt="Crude Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Desert_Lantern.png" title="Desert Lantern" alt="Desert Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Desert_Lantern_Tall.png" title="Desert Lantern Tall" alt="Desert Lantern Tall" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Desert_Torch.png" title="Desert Torch" alt="Desert Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Feran_Candle.png" title="Feran Candle" alt="Feran Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Feran_Chandelier.png" title="Feran Chandelier" alt="Feran Chandelier" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Feran_Torch.png" title="Feran Torch" alt="Feran Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Feran_Torch_Tall.png" title="Feran Torch Tall" alt="Feran Torch Tall" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Frozen_Castle_Lamp.png" title="Frozen Castle Lamp" alt="Frozen Castle Lamp" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Frozen_Castle_Secondary_Lamp.png" title="Frozen Castle Secondary Lamp" alt="Frozen Castle Secondary Lamp" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Human_Ruins_Candle.png" title="Human Ruins Candle" alt="Human Ruins Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Human_Ruins_Lantern.png" title="Human Ruins Lantern" alt="Human Ruins Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Human_Ruins_Torch.png" title="Human Ruins Torch" alt="Human Ruins Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Jungle_Candle.png" title="Jungle Candle" alt="Jungle Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Jungle_Torch.png" title="Jungle Torch" alt="Jungle Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Kweebec_Candle.png" title="Kweebec Candle" alt="Kweebec Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Kweebec_Lantern.png" title="Kweebec Lantern" alt="Kweebec Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Lumberjack_Lamp.png" title="Lumberjack Lamp" alt="Lumberjack Lamp" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Lumberjack_Lantern.png" title="Lumberjack Lantern" alt="Lumberjack Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Scarak_Hive_Lamp.png" title="Scarak Hive Lamp" alt="Scarak Hive Lamp" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Scarak_Hive_Lantern.png" title="Scarak Hive Lantern" alt="Scarak Hive Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Tavern_Candle.png" title="Tavern Candle" alt="Tavern Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Tavern_Chandelier.png" title="Tavern Chandelier" alt="Tavern Chandelier" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Dark_Candle.png" title="Temple Dark Candle" alt="Temple Dark Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Emerald_Torch.png" title="Temple Emerald Torch" alt="Temple Emerald Torch" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Light_Lantern.png" title="Temple Light Lantern" alt="Temple Light Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Scarak_Lamp.png" title="Temple Scarak Lamp" alt="Temple Scarak Lamp" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Scarak_Lantern.png" title="Temple Scarak Lantern" alt="Temple Scarak Lantern" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Wind_Candle.png" title="Temple Wind Candle" alt="Temple Wind Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Furniture_Temple_Wind_Chandelier.png" title="Temple Wind Chandelier" alt="Temple Wind Chandelier" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Prototype_NumericalState_Candle.png" title="Prototype NumericalState Candle" alt="Prototype NumericalState Candle" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Prototype_NumericalState_Candle2.png" title="Prototype NumericalState Candle2" alt="Prototype NumericalState Candle2" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Prototype_NumericalState_Candle3.png" title="Prototype NumericalState Candle3" alt="Prototype NumericalState Candle3" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/lights/Wood_Torch_Wall.png" title="Wood Torch Wall" alt="Wood Torch Wall" className="furniture-icon" loading="lazy" />
    </div>
  </details>
- um **assento** <img src="/img/furniture/seats/Bench_Alchemy.png" width="22" align="absmiddle" title="Bench Alchemy" /> <img src="/img/furniture/seats/Bench_Anvil.png" width="22" align="absmiddle" title="Bench Anvil" /> <img src="/img/furniture/seats/Bench_Arcane.png" width="22" align="absmiddle" title="Bench Arcane" />  (49 variants)
  <details>
    <summary>Ver todas as cadeiras, bancos e sofás (49)</summary>
    <div className="furniture-gallery">
      <img src="/img/furniture/seats/Bench_Alchemy.png" title="Bench Alchemy" alt="Bench Alchemy" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Anvil.png" title="Bench Anvil" alt="Bench Anvil" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Arcane.png" title="Bench Arcane" alt="Bench Arcane" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Architects.png" title="Bench Architects" alt="Bench Architects" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Armory.png" title="Bench Armory" alt="Bench Armory" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Armour.png" title="Bench Armour" alt="Bench Armour" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Carpenter.png" title="Bench Carpenter" alt="Bench Carpenter" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Cooking.png" title="Bench Cooking" alt="Bench Cooking" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Furnace.png" title="Bench Furnace" alt="Bench Furnace" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Furnace_Simple.png" title="Bench Furnace Simple" alt="Bench Furnace Simple" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Furniture.png" title="Bench Furniture" alt="Bench Furniture" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Loom.png" title="Bench Loom" alt="Bench Loom" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Lumbermill.png" title="Bench Lumbermill" alt="Bench Lumbermill" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Memories.png" title="Bench Memories" alt="Bench Memories" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Salvage.png" title="Bench Salvage" alt="Bench Salvage" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Tannery.png" title="Bench Tannery" alt="Bench Tannery" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Trough.png" title="Bench Trough" alt="Bench Trough" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Bench_Weapon.png" title="Bench Weapon" alt="Bench Weapon" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Deco_Scrap_Chair.png" title="Deco Scrap Chair" alt="Deco Scrap Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Ancient_Bench.png" title="Ancient Bench" alt="Ancient Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Ancient_Chair.png" title="Ancient Chair" alt="Ancient Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Castle_Bench.png" title="Castle Bench" alt="Castle Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Crude_Stool.png" title="Crude Stool" alt="Crude Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Desert_Chair.png" title="Desert Chair" alt="Desert Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Faun_Stool.png" title="Faun Stool" alt="Faun Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Feran_Bench.png" title="Feran Bench" alt="Feran Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Feran_Stool.png" title="Feran Stool" alt="Feran Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Frozen_Castle_Bench.png" title="Frozen Castle Bench" alt="Frozen Castle Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Frozen_Castle_Chair.png" title="Frozen Castle Chair" alt="Frozen Castle Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Grand_Wizard_Bench.png" title="Grand Wizard Bench" alt="Grand Wizard Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Grand_Wizard_Chair.png" title="Grand Wizard Chair" alt="Grand Wizard Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Human_Ruins_Bench.png" title="Human Ruins Bench" alt="Human Ruins Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Human_Ruins_Chair.png" title="Human Ruins Chair" alt="Human Ruins Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Human_Ruins_Stool.png" title="Human Ruins Stool" alt="Human Ruins Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Jungle_Bench.png" title="Jungle Bench" alt="Jungle Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Jungle_Chair.png" title="Jungle Chair" alt="Jungle Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Kweebec_Stool.png" title="Kweebec Stool" alt="Kweebec Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Lumberjack_Chair.png" title="Lumberjack Chair" alt="Lumberjack Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Tavern_Bench.png" title="Tavern Bench" alt="Tavern Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Tavern_Chair.png" title="Tavern Chair" alt="Tavern Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Tavern_Stool.png" title="Tavern Stool" alt="Tavern Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Temple_Dark_Stool.png" title="Temple Dark Stool" alt="Temple Dark Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Temple_Emerald_Stool.png" title="Temple Emerald Stool" alt="Temple Emerald Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Temple_Light_Bench.png" title="Temple Light Bench" alt="Temple Light Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Temple_Light_Stool.png" title="Temple Light Stool" alt="Temple Light Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Temple_Wind_Stool.png" title="Temple Wind Stool" alt="Temple Wind Stool" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Village_Bench.png" title="Village Bench" alt="Village Bench" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Village_Chair.png" title="Village Chair" alt="Village Chair" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/seats/Furniture_Village_Stool.png" title="Village Stool" alt="Village Stool" className="furniture-icon" loading="lazy" />
    </div>
  </details>
- uma **mesa** <img src="/img/furniture/tables/Food_Skewer_Vegetable.png" width="22" align="absmiddle" title="Food Skewer Vegetable" /> <img src="/img/furniture/tables/Furniture_Ancient_Table.png" width="22" align="absmiddle" title="Ancient Table" /> <img src="/img/furniture/tables/Furniture_Crude_Table.png" width="22" align="absmiddle" title="Crude Table" />  (19 variants)
  <details>
    <summary>Ver todas as mesas, escrivaninhas e balcões (19)</summary>
    <div className="furniture-gallery">
      <img src="/img/furniture/tables/Food_Skewer_Vegetable.png" title="Food Skewer Vegetable" alt="Food Skewer Vegetable" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Ancient_Table.png" title="Ancient Table" alt="Ancient Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Crude_Table.png" title="Crude Table" alt="Crude Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Desert_Table.png" title="Desert Table" alt="Desert Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Feran_Table.png" title="Feran Table" alt="Feran Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Frozen_Castle_Table.png" title="Frozen Castle Table" alt="Frozen Castle Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Grand_Wizard_Table.png" title="Grand Wizard Table" alt="Grand Wizard Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Human_Ruins_Desk.png" title="Human Ruins Desk" alt="Human Ruins Desk" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Human_Ruins_Table.png" title="Human Ruins Table" alt="Human Ruins Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Jungle_Table.png" title="Jungle Table" alt="Jungle Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Kweebec_Table.png" title="Kweebec Table" alt="Kweebec Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Lumberjack_Table.png" title="Lumberjack Table" alt="Lumberjack Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Tavern_Table.png" title="Tavern Table" alt="Tavern Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Temple_Dark_Table.png" title="Temple Dark Table" alt="Temple Dark Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Temple_Emerald_Table.png" title="Temple Emerald Table" alt="Temple Emerald Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Temple_Light_Table.png" title="Temple Light Table" alt="Temple Light Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Temple_Wind_Table.png" title="Temple Wind Table" alt="Temple Wind Table" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Village_Counter.png" title="Village Counter" alt="Village Counter" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/tables/Furniture_Village_Table.png" title="Village Table" alt="Village Table" className="furniture-icon" loading="lazy" />
    </div>
  </details>
- uma **cama** <img src="/img/furniture/beds/Furniture_Ancient_Bed.png" width="22" align="absmiddle" title="Ancient Bed" /> <img src="/img/furniture/beds/Furniture_Crude_Bed.png" width="22" align="absmiddle" title="Crude Bed" /> <img src="/img/furniture/beds/Furniture_Desert_Bed.png" width="22" align="absmiddle" title="Desert Bed" />  (16 variants)
  <details>
    <summary>Ver todas as camas (16)</summary>
    <div className="furniture-gallery">
      <img src="/img/furniture/beds/Furniture_Ancient_Bed.png" title="Ancient Bed" alt="Ancient Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Crude_Bed.png" title="Crude Bed" alt="Crude Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Desert_Bed.png" title="Desert Bed" alt="Desert Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Feran_Bed.png" title="Feran Bed" alt="Feran Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Frozen_Castle_Bed.png" title="Frozen Castle Bed" alt="Frozen Castle Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Grand_Wizard_Bed.png" title="Grand Wizard Bed" alt="Grand Wizard Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Human_Ruins_Bed.png" title="Human Ruins Bed" alt="Human Ruins Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Jungle_Bed.png" title="Jungle Bed" alt="Jungle Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Kweebec_Bed.png" title="Kweebec Bed" alt="Kweebec Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Lumberjack_Bed.png" title="Lumberjack Bed" alt="Lumberjack Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Royal_Magic_Bed.png" title="Royal Magic Bed" alt="Royal Magic Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Tavern_Bed.png" title="Tavern Bed" alt="Tavern Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Temple_Dark_Bed.png" title="Temple Dark Bed" alt="Temple Dark Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Temple_Emerald_Bed.png" title="Temple Emerald Bed" alt="Temple Emerald Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Temple_Light_Bed.png" title="Temple Light Bed" alt="Temple Light Bed" className="furniture-icon" loading="lazy" />
      <img src="/img/furniture/beds/Furniture_Village_Bed.png" title="Village Bed" alt="Village Bed" className="furniture-icon" loading="lazy" />
    </div>
  </details>

Para verificar sua construção, aponte um **Projeto de Casa** (House Blueprint) para a cama.

![Projeto de Casa](/img/HouseBlueprint.png)

A ferramenta dirá se a estrutura é válida e o que está faltando. Detalhes em
[Construindo uma casa](houses/building-a-house.md).

## 3. Deixe que ela reivindique a cama

Assim que a casa estiver pronta, o NPC caminhará até a cama e registrará aquele lugar como seu. A partir de então ela mora lá: volta para dormir, come dos baús daquela casa e abre a porta ao entrar.

Use o **Livro do Estalajadeiro** (Innkeeper's Ledger) para verificar quem mora onde.

![Livro do Estalajadeiro](/img/InnkeepersLedger.png)

## 4. Coloque comida

Coloque um baú **dentro da casa** e deixe comida nele. NPCs vão procurar por um baú dentro de um raio de 24 blocos quando estiverem com fome.

:::caution O baú deve pertencer a uma casa
NPCs usam apenas baús que pertencem a uma casa reconhecida. Um baú largado no meio do nada é ignorado — e é isso também que os mantém longe dos baús de tesouro espalhados pelo mundo.
:::

Veja o que eles realmente conseguem alcançar usando a **Lupa do Intendente** (Quartermaster's Glass).

![Lupa do Intendente](/img/QuartermastersGlass.png)

Ela lista cada baú registrado, a que casa ele pertence e quanta comida tem dentro.

## 5. Fale com ela

Aponte para o NPC e aperte **F**, ou clique com o botão direito. Isso abre o painel de interação, com fome, energia, humor, traços, gostos e as ações disponíveis.

<div style={{textAlign: 'center'}}>
  <img src="/img/interacting_panel.png" alt="Painel de Interação do NPC" />
</div>

Os resultados das interações são calculados com base no status do relacionamento, humor e traços:
- <img src="/img/icon_flirt.svg" width="20" height="20" align="absmiddle" /> **Flertar (Flirt):** Aceito por parceiros ou NPCs tímidos; rejeitado por inimigos e NPCs irritados.
- <img src="/img/icon_joke.svg" width="20" height="20" align="absmiddle" /> **Piada (Joke):** Falha totalmente com inimigos, melhora o humor de parceiros tristes/irritados.
- <img src="/img/icon_gift.svg" width="20" height="20" align="absmiddle" /> **Presente (Gift):** Comida dada quando a fome está abaixo de 70 será comida imediatamente, restaurando saúde e alterando a diversão.

Veja [Interagindo com NPCs](interacting.md).

## 6. Deixe o tempo passar

O mod é deliberadamente lento. Começando de 100 de fome, um NPC leva cerca de 4h10 para começar a
procurar comida e ~10h25 para largar tudo e comer. Aos 5 de fome ele chora e se recusa a trabalhar,
mas a fome não o mata. Aumente `hungerDecayMultiplier` no `simtale-config.json` se quiser um ritmo
mais rápido.

---

## Problemas iniciais comuns

| Sintoma | Causa provável |
|---|---|
| O NPC não dorme | A cama não está registrada, ou não há uma casa válida. Verifique com o **Livro do Estalajadeiro**. |
| O NPC não come | O baú não pertence a uma casa. Verifique com a **Lupa do Intendente**. |
| Nenhum NPC aparece sozinho | NPCs não nascem mais automaticamente. Você deve craftar e usar um Contrato de Imigração. |
| A casa é rejeitada | Faltam móveis ou o espaço não está fechado. O **Projeto de Casa** diz qual o problema. |
