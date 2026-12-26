# Moje televize

![Android TV 9+](https://img.shields.io/badge/Android_TV-9%2B-23744b)
![Verze 0.9](https://img.shields.io/badge/verze-0.9-1657a5)

**Česká domovská obrazovka pro Android TV.** Zobrazuje jen podporované aplikace, které lze na dané televizi spustit. Šipkami vyberete službu, tlačítkem OK ji otevřete a šipkou dolů přejdete k pořadům.

**[Stáhnout podepsané APK 0.9](https://github.com/RobertBenedikt/moje-televize/raw/refs/heads/main/apk/MojeTV-0.9.apk)** · [Instalace](#instalace) · [Ovládání](#ovládání) · [Vlastní sestavení](docs/build.md) · [Kontrolní součet](SHA256SUMS)

![Moje televize 0.8 se zvýrazněnou pátou dlaždicí Přehraj.to](docs/tile-0.8.jpg)

## Automatické uspořádání ve verzi 0.9

Launcher kontroluje **Lepší.TV, Netflix, HBO Max, ČT iVysílání a Přehraj.to**. Když některou aplikaci vypnete nebo odinstalujete, zmizí její dlaždice, doporučení i položky v řádku Pokračovat ve sledování. Ostatní dlaždice se posunou doleva a zachovají si pořadí. Bez iVysílání se nenačítají ani webové tipy ČT.

Po instalaci nebo opětovném zapnutí se služba vrátí automaticky. Kontrola probíhá při změně aplikací i při návratu na plochu. Každá televize má vlastní nabídku. Pokud není dostupná žádná podporovaná služba, tlačítko **OK** otevře nastavení. Odtud přejděte do **Nastavení Android TV → Aplikace**.

## Přehraj.to

Nainstalujte [Přehraj.to pro Android TV](https://play.google.com/store/apps/details?id=to.prehraj.app) a stiskněte **Domů**. Vyberte poslední dlaždici, potvrďte **OK** a přihlaste se přímo v Přehraj.to.

**Kde najdu rozkoukané pořady?** V Přehraj.to otevřete **Sledovat znovu**. Launcher umí načíst doporučení i pokračování, pokud je služba předá systému Android TV. Při testu Přehraj.to 1.0.75 na obou zařízeních po přihlášení neposkytlo ani jeden typ záznamu. Prázdné řádky se automaticky skryjí.

## Proč Moje televize

- **Stálé pořadí služeb.** Dlaždice zůstávají nahoře i při procházení dalších řádků. Bílý rámeček vždy ukazuje, co otevře tlačítko OK.
- **Klidná obrazovka.** Launcher nepřidává reklamy, nepřehrává videoukázky a nevyžaduje vlastní účet. Obsah nabídek určují jednotlivé služby.
- **Vhodné i pro starší box.** Aplikace načítá náhledy pro viditelné karty na pozadí. Při jednom měření po procházení obou obrazovek na Xiaomi Mi Box S s 2 GB RAM zabírala přibližně 14 MiB paměti (PSS). Spotřeba se mění podle načtených obrázků.
- **Původní ovladač stačí.** Rozhraní je v češtině, včetně data, hodin a nápovědy. Při nastavení jako výchozí launcher se zobrazí po startu i po stisknutí Domů.

## Když se Wi-Fi připojí později než televize

Od verze 0.6 se už zobrazené obrázky čtou z místní mezipaměti, pokud je systém dosud nesmazal a adresa obrázku zůstala stejná. Po připojení k síti se načte čerstvá nabídka. Pokud mezitím sledujete pořad, obnova počká na návrat na plochu.

- Viditelné karty po chybě zkusí obrázek stáhnout znovu za 3, 6, 12 a dále dvojnásobek sekund až po interval 5 minut. Nabídka ČT se při chybě zkusí načíst znovu za 5, 10 a 20 sekund.
- Složka obrázků má limit 30 MB. Přednost mají naposledy použité obrázky. Poškozený obrázek se při dalším načtení zahodí a stáhne znovu.
- Soukromá mezipaměť aplikace může obsahovat i náhledy rozkoukaných pořadů. Vymazat ji lze v nastavení Android TV u aplikace Moje televize volbou **Vymazat mezipaměť**. Další načtení potom vyžaduje síť.
- Oprávnění ACCESS_NETWORK_STATE slouží ke sledování dostupnosti připojení. Launcher nemění nastavení Wi-Fi.

## Spořič s hodinami a počasím

![Spořič na Xiaomi Mi Boxu s ukázkou počasí pro Prahu](docs/sporic.png)

V nabídce **Nastavení → Spořič obrazovky** zvolte **Spustit náhled**. Běžné tlačítko ovladače vrátí domovskou obrazovku. Blok s časem se každou minutu pomalu přesune. Čas a české datum vycházejí z nastavení TV.

Od verze 0.7 se čas, datum a počasí během přesunu vykreslí do samostatné vrstvy. Televize posouvá její obsah nejvýše dvacetkrát za sekundu a po dokončení animace vrstvu uvolní. Hodiny i ikony se aktualizují při změně minuty nebo počasí. Vzhled, trasa, výběr města i nastavení jasu zůstávají stejné.

- **Lokalita počasí** – napište jméno obce, potvrďte hledání na klávesnici a vyberte výsledek podle kraje a země. Výchozí lokalitou je Praha. Každá TV má vlastní nastavení.
- **Nečinnost na ploše** – výchozí jsou 2 minuty. Lze vybrat 1, 2, 3, 5, 10, 15, 20 či 30 minut nebo časovač vypnout. Platí jen při zobrazení launcheru. Při sledování jiné aplikace časovač neběží.
- **Jas spořiče** – upraví intenzitu kresby na černém pozadí od 25 do 100 %, standardně 85 %. Nastavení podsvícení TV se nemění.
- **Systémový spořič Android TV** – pokud chcete nahradit i Google Backdrop, zvolte v systému Android TV spořič **Moje televize – hodiny**. Pokud se otevřou jen hlavní nastavení, přejděte do předvoleb zařízení a vyhledejte spořič obrazovky. Systém má vlastní časový limit, který může nastat dříve. Launcher nemění systémové časy ani nebrání uspání.

Zdrojem počasí je [Open-Meteo](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), místopis pochází z [GeoNames](https://www.geonames.org/). Aplikace převádí kódy počasí na český popis a ikony a zaokrouhluje teplotu na celé stupně. Při hledání odešle zadaný název, pro počasí souřadnice zvolené obce zaokrouhlené na dvě desetinná místa. Nevyžaduje oprávnění k poloze. Během zobrazení obnovuje údaje po 30 minutách. Po hodině označí starší údaj a po dvou hodinách ho skryje. Hodiny fungují i offline.

## Aktualizace přes Wi-Fi bez ADB

Od verze 0.4 launcher při otevřené ploše kontroluje jednou za 24 hodin [update.json](update.json) na GitHubu. Kontrola je standardně zapnutá. Během přehrávání v jiné aplikaci launcher novou kontrolu nespouští. Po chybě připojení zkusí automatickou kontrolu nejdříve za hodinu.

1. Pro okamžitou kontrolu zvolte **Nastavení → Aktualizace přes GitHub → Zkontrolovat nyní**. Ve stejném dialogu můžete automatické kontroly vypnout.
2. Pokud je k dispozici novější verze, stáhne se do dočasného úložiště. Launcher porovná SHA-256, balíček, verzi a podpisový certifikát. Při neshodě instalaci nenabídne.
3. Zvolte **Instalovat** nebo **Později**. Při prvním použití může Android vyžadovat povolení instalace z tohoto zdroje pro Moji televizi. Po povolení se vraťte a spusťte kontrolu znovu.
4. Aktualizaci potvrďte v systémovém instalátoru. Android TV 9 a 10 vyžadují součinnost uživatele. Původní aplikaci neodinstalovávejte. Po instalaci stiskněte Domů.

Kontrola a stahování kontaktují GitHub přes HTTPS. Launcher neposílá na GitHub seznam pořadů. Vlastní sestavení s jiným klíčem odmítne oficiální aktualizaci.

## Pokračovat ve sledování

Pokud aplikace poskytují rozkoukané pořady nebo další epizody přes Android TV Watch Next, uvidíte je v prvním řádku pod dlaždicemi. Po návratu se seznam obnoví. Posun přehrávání se ukáže, pokud služba poskytne délku a uloženou pozici. Řádek s běžnými doporučeními může zůstat prázdný i při dostupném pokračování.

Na sdílené TV mohou být viditelné položky z jiného profilu. V nabídce Nastavení můžete pokračování skrýt. Přehrávání a věková omezení řídí příslušná aplikace.

## Odkud pocházejí doporučení

| Služba | Zdroj nabídky | Počet při testu na Xiaomi TV |
| --- | --- | ---: |
| Lepší.TV | Kanál aplikace v Android TV | 50 |
| Netflix | Kanál aplikace v Android TV | 15 |
| HBO Max | Kanál aplikace v Android TV | 0 |
| ČT iVysílání | Veřejná sekce [iVysílání doporučuje](https://www.ceskatelevize.cz/ivysilani/) | 3 |
| Přehraj.to | Kanál aplikace v Android TV | 0 |

![Výběr pořadu v řádku ČT pod nabídkou Netflixu, nahoře zůstává všech pět dlaždic](docs/rows-0.8.jpg)

Oba snímky plochy pocházejí z verze 0.8 na Xiaomi TV s Android TV 10. Řádek **Pokračovat ve sledování** je na nich skrytý. Počty zachycují jednu kontrolu nabídky. Liší se podle zařízení, profilu, regionu a verze aplikace.

U systémových doporučení launcher předá odkaz příslušné aplikaci. Když se odkaz nepodaří otevřít, zkusí spustit aplikaci samotnou.

**U ČT** se zobrazí název pořadu a tlačítko pro otevření iVysílání. Titul je potřeba vyhledat ručně. Řádek můžete v nastavení skrýt. Při změně struktury webu může přestat fungovat, ostatní služby na něm nezávisí.

## Ovládání

| Tlačítko | Funkce |
| --- | --- |
| ← → | Výběr aplikace nebo dalšího pořadu v řádku |
| ↑ ↓ | Přechod mezi aplikacemi, nabídkami a nastavením. Prázdné řádky se přeskakují. |
| OK | Spuštění aplikace, otevření pořadu nebo potvrzení volby |
| Zpět | Z nabídky pořadů se vrátíte na první dlaždici. |
| Domů | Po nastavení výchozí obrazovky otevře Moji televizi. |
| Menu | Otevře nastavení. Stejná nabídka je dostupná pod posledním řádkem. |

V nastavení lze otevřít systémové nastavení Android TV, obnovit nabídku, skrýt či zobrazit tipy ČT a spravovat oprávnění. Aplikace kontroluje stáří nabídky při návratu a během zobrazení. Po dvou hodinách ji znovu načte.

## Instalace

Minimem je Android 9 (API 28). Verze 0.8 byla testována na **Xiaomi Mi Box S, MIBOX4, Android TV 9** a **Xiaomi MiTV-AESP0, Android TV 10**. Na dalších zařízeních se mohou možnosti volby domovské obrazovky a přístup ke kanálům lišit. Root na testovaném boxu nebyl potřeba.

1. Nainstalujte používané televizní aplikace, otevřete je a přihlaste se. Předplatné ani aplikace poskytovatelů nejsou součástí APK.
2. Stáhněte APK z odkazu nahoře a otevřete jej ve správci souborů na TV. Případné povolení instalace z tohoto zdroje můžete poté opět vypnout. Alternativou je instalace přes ADB popsaná níže.
3. Otevřete **Moje televize** ze seznamu aplikací. Povolte čtení televizního programu. Bez něj můžete spouštět aplikace, ale systémové řádky mohou být prázdné.
4. Vyzkoušejte šipky, OK a návrat z aplikací. Teprve poté případně nastavte Moji televizi jako výchozí.

### Instalace přes ADB

S připojeným a autorizovaným boxem spusťte v kořeni staženého projektu následující příkazy. První příkaz ověří soubor na Linuxu. Pokud máte připojeno více zařízení, zvolte správné pomocí `adb -s SERIAL`.

```bash
sha256sum -c SHA256SUMS
adb devices
adb install -r apk/MojeTV-0.9.apk
adb shell am start -n cz.domaci.televize/.Main
```

Otisk SHA-256 podpisového certifikátu verze 0.9 je `12fa9d5c8116f7fba07847c3d671fb69cbc111c5e920f86a50361ebbb9c324b0`.

### Tlačítko Domů a automatický start

Pokud systém nabízí výběr domovské aplikace, zvolte Moje televize. Přes ADB lze nejprve ověřit spuštění a potom nastavit výchozí obrazovku.

```bash
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.HOME -n cz.domaci.televize/.Home
adb shell cmd package set-home-activity --user 0 cz.domaci.televize/.Home
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

Výsledkem má být `cz.domaci.televize/.Home`. Na testovaném Mi Boxu měl Google launcher vyšší prioritu i po hlášení `Success`.

**Pouze pro stejnou konfiguraci Mi Boxu** s výsledkem `com.google.android.tvlauncher/.MainActivity`, fungující Moje televize a dostupným ADB pro návrat jsme použili následující vratné vypnutí původního launcheru. V jiném prostředí tento krok vynechte. Původní launcher neodinstalovávejte.

```bash
adb shell pm disable-user --user 0 com.google.android.tvlauncher
adb shell input keyevent 3
```

Zkontrolujte obrazovku. Na testovaném boxu jsme ověřili návrat z Nastavení a automatické spuštění po restartu. Pokud obrazovka nenaběhne, hned obnovte původní launcher.

### Návrat k původní obrazovce

**Než odeberete Moji televizi, obnovte funkční domovskou obrazovku.** Pro výše uvedený Mi Box použijte následující postup.

```bash
adb shell pm enable --user 0 com.google.android.tvlauncher
adb shell cmd package set-home-activity --user 0 com.google.android.tvlauncher/.MainActivity
adb shell input keyevent 3
```

Až uvidíte původní plochu, můžete Moji televizi odinstalovat přes Nastavení. Po dokončení práce vypněte nepotřebné ladění.

## Když se doporučení nezobrazují

- **Chybí všechny systémové řádky.** Zkontrolujte oprávnění ke čtení TV programu v nastavení aplikace a vyberte Obnovit nabídku.
- **Chybí jen jedna služba.** Otevřete její aplikaci, ověřte profil a vraťte se na plochu. Poskytovatel musí zveřejnit položky v Android TV.
- **Chybí obrázky nebo tipy ČT.** Zkontrolujte připojení k internetu. Načítání může ovlivnit i změna webu nebo nedostupná adresa obrázku.

## Soukromí a vývoj

Launcher čte nabídky ze systémové databáze Android TV. Přes internet načítá obrázky poskytovatelů a při zapnutých tipech ČT veřejnou stránku iVysílání. Nežádá přihlašovací údaje ke službám a neobsahuje vlastní analytiku. Kód aplikace je v [Main.java](Main.java), oprávnění v [manifestu](AndroidManifest.xml).

**0.9** automaticky skrývá nedostupné služby. **0.8** přidává volitelnou dlaždici Přehraj.to. **0.7** omezuje práci procesoru při pohybu hodin. **0.6** obnovuje nabídku po připojení k síti, opakuje stahování a ukládá náhledy na disk. **0.5** přináší hodiny s počasím. **0.4** přidává kontrolu aktualizací z GitHubu. **0.3** přinesla pokračování ve sledování. **0.2** přidává podporu systémové funkce HOME. **0.1** přinesla samostatnou aplikaci, čtyři dlaždice a řádky doporučení. [Sestavení a podpis vlastního APK](docs/build.md).

## Autoři a poděkování

![Developed with OpenAI Codex](https://img.shields.io/badge/Developed_with-OpenAI_Codex-412991?logo=openai&logoColor=white)

**Robert Benedikt** · Nezávislý komunitní projekt.

- **Robert Benedikt** – tvůrce a správce projektu, požadavky, návrh ovládání a ověření při běžném používání.
- **OpenAI Codex (GPT-6)** – návrh rozhraní, implementace, sestavení aplikace, testování na zařízení a dokumentace.

*Projekt vznikl ve spolupráci Roberta Benedikta a OpenAI Codex.*

Moje televize je nezávislá na uvedených službách. Názvy, značky a náhledy pořadů patří příslušným vlastníkům.

### Podpis EntryTax · 26. 12. 2026

Položka O aplikaci zobrazuje „Powered with ❤️ EntryTax s.r.o.“. Ověřena kompilace zdrojů proti Android SDK 35. Změna bude dostupná po příštím vydání APK.
