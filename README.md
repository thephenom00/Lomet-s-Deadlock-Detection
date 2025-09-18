# DSV Semestrální práce
|                                    |                                  |
| ---------------------------------- | -------------------------------- |
| **Jméno**                          | Duc Thang Le                     |
| **Programovací jazyk**             | Java                             |
| **Komunikační vrstva**             | RMI                              |
| **Funkce**                         | Detekce uváznutí                 |
| **Algoritmus**                     | Lometovy algoritmy               |

## Popis
Tento projekt implementuje distribuovaný algoritmus pro detekci uváznutí na základě globálního udržování grafu závislostí, známého také jako Lometovy algoritmy. Cílem je zajistit, aby procesy při alokaci více zdrojů současně dokázaly předem odeslat žádosti o tyto zdroje, a tím předcházet deadlockům nebo je včas detekovat.

## Princip fungování
1. **Předběžné žádosti**: \
Pokud proces (např. P2) potřebuje současně více zdrojů (např. R1 a R2), před jejich využitím odešle předběžné žádosti na všechny tyto zdroje.

2. **Kritická sekce a aktualizace grafu závislostí**: \
Před samotným přidělením zdrojů spustí daný proces kritickou sekci, v jejímž rámci odešle informaci o předběžných žádostech všem ostatním procesům. Každý proces poté na základě obdržených informací aktualizuje svůj globální graf závislostí, aby zahrnoval nové předběžné požadavky.

3. **Detekce deadlocku**: \
Díky tomu, že každý proces udržuje aktuální graf závislostí, může detekovat, zda by přidělení konkrétního zdroje vedlo k cyklu a tedy k deadlocku.

## Příklad situace

<div align="center">
<img src="obrazek.png" width="600"/>
</div>


- Process 1 (**P1**) požaduje zdroje **R1** a **R3**.
- Process 2 (**P2**) požaduje zdroje **R2** a **R1**.
- Process 3 (**P3**) požaduje zdroje **R3** a **R2**.

V této konfiguraci vzniká problém: <br />

**P1** získá **R1**. <br />
**P2** získá **R2**.

Pokud by v tuto chvíli **P3** získal **R3**, vznikl by cyklus v grafu závislostí, což by způsobilo deadlock. Proto **P3** nemůže **R3** okamžitě dostat a musí počkat, než **P1** uvolní **R3**. Jakmile **P1** uvolní **R3**, **P3** si ho může vzít, a až se uvolní **R1**, může ho následně převzít **P2**.

***Poznámka**: V tomto projektu je implementována aposteriorní metoda, kdy proces získá zdroj, který může **deadlock** vytvořit a až následně dojde k detekci deadlocku a uvolnění tohoto zdroje.*

## Návod na spuštění
1. Spusťte 5 různých zařízeních s různými IP adresami. Ve složce /scripts spusťte na prvním zařízení skript **1_start.sh**, který spustí první node a na zbylých zařízeních script **1_start_join.sh**, které spustí všechny ostatní nodes a připojí se na první.
2. Následně na kterémkoli z nich spusťtě script **get_resources.sh**, který v každém node zažádá o resources tak, aby došlo k uváznutí.
3. Na každém node je možné spustit **3_kill.sh**, který zabije běžící node, aniž by ovlivnil běh programu.

