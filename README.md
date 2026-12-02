# Лаб 12: Загварт суурилсан тест ба мини model checker

**Овог нэр:** Ч.Оюумаа

**Оюутны код:** B232270133

```text
$ java -version
openjdk version "27.0.1.1" 2026-11-17
OpenJDK Runtime Environment Homebrew (build 27.0.1.1)
OpenJDK 64-Bit Server VM Homebrew (build 27.0.1.1, mixed mode, sharing)

$ mvn -version
Apache Maven 3.10.2 (61b8bc355f4c4325463c22aa9afe4e7811a290f8)
Maven home: /opt/homebrew/Cellar/maven/3.10.2/libexec
Java version: 27.0.1.1, vendor: Homebrew, runtime: /opt/homebrew/Cellar/openjdk/27.0.1.1/libexec/openjdk.jdk/Contents/Home
Default locale: en_MN, platform encoding: UTF-8, time zone: Asia/Ulaanbaatar
OS name: "mac os x", version: "26.1", arch: "aarch64", family: "mac"
```

---

## Хэсэг A: FSM (Mermaid)

```mermaid
stateDiagram-v2
    [*] --> IDLE : new GumballMachine(n) [n > 0]
    [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]

    IDLE --> READY : insertCoin / hasCoin=true (true)
    IDLE --> IDLE : ejectCoin / үл тоомсорлоно (false)
    IDLE --> IDLE : turnCrank / үл тоомсорлоно (false)
    IDLE --> IDLE : refill(n) [n > 0] / gumballs += n (true)

    READY --> READY : insertCoin / илүү зоос буцаана (false)
    READY --> IDLE : ejectCoin / зоос буцаана, hasCoin=false (true)
    READY --> IDLE : turnCrank [gumballs > 1] / бохь гаргана (true)
    READY --> SOLD_OUT : turnCrank [gumballs == 1] / бохь гаргана (true)
    READY --> READY : refill(n) [n > 0] / gumballs += n (true)

    SOLD_OUT --> SOLD_OUT : insertCoin / зоос шууд буцаана (false)
    SOLD_OUT --> SOLD_OUT : ejectCoin / үл тоомсорлоно (false)
    SOLD_OUT --> SOLD_OUT : turnCrank / үл тоомсорлоно (false)
    SOLD_OUT --> IDLE : refill(n) [n > 0] / gumballs += n (true)

    note right of SOLD_OUT
        refill(n) [n <= 0] / false, аль ч төлөвт өөрчлөлтгүй
    end note
```

13 шилжилт (IDLE 4, READY 5, SOLD_OUT 4) + эхлэлийн 2. READY + turnCrank нь guard-аараа хоёр өөр шилжилт болно.

---

## Хэсэг B: Шилжилтийн 100% хамралттай тестүүд

| № | Эх төлөв | Event | Guard | Очих төлөв | Тестийн нэр |
|---|---|---|---|---|---|
| S1 | [*] | new GumballMachine(n) | n > 0 | IDLE | `init_positiveGumballs_goesToIdle` |
| S2 | [*] | new GumballMachine(n) | n == 0 | SOLD_OUT | `init_zeroGumballs_goesToSoldOut` |
| 1 | IDLE | insertCoin | — | READY | `idle_insertCoin_goesToReady` |
| 2 | IDLE | ejectCoin | — | IDLE (false) | `idle_ejectCoin_ignoredStaysIdle` |
| 3 | IDLE | turnCrank | — | IDLE (false) | `idle_turnCrank_ignoredStaysIdle` |
| 4 | IDLE | refill(n) | n > 0 | IDLE | `idle_refillPositive_staysIdleAndAddsGumballs` |
| 5 | READY | insertCoin | — | READY (false) | `ready_insertCoin_ignoredStaysReady` |
| 6 | READY | ejectCoin | — | IDLE | `ready_ejectCoin_goesToIdle` |
| 7 | READY | turnCrank | gumballs > 1 | IDLE | `ready_turnCrankWithMoreThanOne_goesToIdle` |
| 8 | READY | turnCrank | gumballs == 1 | SOLD_OUT | `ready_turnCrankWithLastOne_goesToSoldOut` |
| 9 | READY | refill(n) | n > 0 | READY | `ready_refillPositive_staysReadyAndAddsGumballs` |
| 10 | SOLD_OUT | insertCoin | — | SOLD_OUT (false) | `soldOut_insertCoin_rejectedStaysSoldOut` |
| 11 | SOLD_OUT | ejectCoin | — | SOLD_OUT (false) | `soldOut_ejectCoin_ignoredStaysSoldOut` |
| 12 | SOLD_OUT | turnCrank | — | SOLD_OUT (false) | `soldOut_turnCrank_ignoredStaysSoldOut` |
| 13 | SOLD_OUT | refill(n) | n > 0 | IDLE | `soldOut_refillPositive_goesToIdle` |
| + | дурын | refill(n) | n <= 0 | өөрчлөлтгүй (false) | `any_refillNonPositive_rejectedNoChange` |

`results/mvn-test-B.txt`: **Tests run: 16, Failures: 0, Errors: 0, Skipped: 0**, BUILD SUCCESS (бүгд ногоон).

**Юу баталсан бэ / юу баталж чадаагүй бэ?**
Тестүүд нь загварын 13 шилжилт (+ эхлэлийн 2) бүрийг дор хаяж нэг удаа гүйцэтгэж, очих төлөв, буцаах утга, үлдэгдэл, dispensed нь спецификацитай таарч байгааг баталж байна. Гэхдээ шилжилт бүрийг зөвхөн нэг бэлтгэлээс, нэг удаа шалгасан тул шилжилтүүдийн дараалал, хослолын дараа инвариантууд (I1–I3) хадгалагдаж байгааг баталж чадахгүй. Мөн бид зөвхөн assert хийсэн талбаруудаа л шалгасан: `hasCoin`-ийг assert хийгээгүй тул энэ талбарын алдаа ногоон тестийн цаана нуугдаж болно.

---

## Хэсэг C: Мини bounded model checker

`src/test/java/mn/edu/must/sqat/ExplorerTest.java`: гүн 0..5, эхний бохь {0, 1, 3}, event {insertCoin, ejectCoin, turnCrank, refill(2)}. Гүнийг өсгөж хайдаг (iterative deepening) тул эхний олдсон зөрчил нь хамгийн богино.

`results/checker-bug.txt`-ийн гаралт (BUILD FAILURE):
```text
=== Bounded model checker (гүн 0..5) ===
Шалгасан дараалал (хоосон орсон): 4095
Шалгасан дараалал (хоосонгүй):   4092
Зөрчилтэй дараалал:              196
Хамгийн богино сөрөг жишээ:      эхний бохь=1, дараалал=[insertCoin, turnCrank], зөрчил=I3 (hasCoin <=> READY) [төлөв=SOLD_OUT, hasCoin=true, gumballs=0]
```

**Хамгийн богино сөрөг жишээ:** эхний бохь = 1, `insertCoin → turnCrank` (2 алхам). Машин SOLD_OUT төлөвт орсон ч `hasCoin == true` хэвээр үлдсэн тул I3 (`hasCoin <=> READY`) зөрчигдсөн.

**Яагаад Хэсэг B алдсан бэ?** Яг энэ шилжилтийг (№8, `ready_turnCrankWithLastOne_goesToSoldOut`) тест хамарсан боловч зөвхөн төлөв, буцаах утга, үлдэгдэл, dispensed-ийг шалгасан, `hasCoin`-ийг шалгаагүй. Шилжилтийн хамралт нь «шилжилт бүрийг ажиллуулсан» гэдгийг л хэлдэг. Харин checker нь дараалал бүрийн эцэст бүх талбарын хоорондох харилцааг (инвариант) шалгадаг тул тестэд «мартагдсан» талбарын алдааг ч барьдаг.
