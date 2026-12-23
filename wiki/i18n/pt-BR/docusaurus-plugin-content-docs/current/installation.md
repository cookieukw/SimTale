---
sidebar_position: 2
title: Instalação
---

# Instalação

## Requisitos

| Item                     | Versão     | Obrigatório                                   |
| ------------------------ | ---------- | --------------------------------------------- |
| Servidor Hytale          | `>=0.9.0-0 <0.10.0` (inclui as pré-releases da 0.9.0) | sim |
| Caskara (banco de dados) | `>= 3.0.4` | sim                                           |
| RuneCore                 | `>= 1.0.12` | sim — usado para aplicar dano e cura aos NPCs |
| Java                     | 25         | apenas para compilar (build)                  |

:::info De onde vêm esses números
`ServerVersion` e `Dependencies` estão no `manifest.json` do mod. O RuneCore fornece as chamadas de
vida e dano dos NPCs usadas pelo SimTale, então os dois jars de dependência precisam estar na pasta.
:::

## Instalar

1. Coloque na pasta `Mods/` do servidor o jar atual do SimTale, `Caskara.jar` (versão 3.0.4 ou superior) e `RuneCore-1.0.12.jar`. A versão atual do SimTale aparece no `manifest.json`; o nome do jar inclui esse número.
2. Inicie o servidor.
3. Entre em um mundo e crafte seu primeiro Contrato de Imigração.

Quando a verificação do mundo encontra mobília nova, o log do servidor começa com
`[SimTale] Scan found`. A mensagem lista camas, baús, postos de trabalho, plantações, banheiras e outros objetos registrados.

## Compilando a partir do código (Build)

```bash
./gradlew deploy
```

A task `deploy` compila o jar e o copia para a pasta `Mods` do Hytale.

:::warning Feche o jogo antes de compilar
A cópia é atômica justamente para evitar problemas, mas compilar com o jogo fechado ainda é mais seguro.
O Hytale monitora a pasta `Mods` e recarrega o mod sozinho quando o arquivo muda — com um
jar de 11 MB, um recarregamento disparado no meio da gravação gerou um erro `ZipException: invalid LOC header` e nenhum NPC foi carregado.
:::

## Verificando se funciona

Entre no jogo, faça (craft) um **Contrato de Imigração** (Immigration Contract), e use-o.

Se um NPC aparecer com um nome próprio e um diamante flutuando sobre a cabeça (o _plumbob_,
que mostra o humor), o mod está rodando.

## Desinstalação

Remova o jar da pasta `Mods`. Os dados dos NPCs continuam no banco de dados do Caskara; reinstalar o mod trará todo mundo
de volta.
