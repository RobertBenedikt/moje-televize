# Vlastní sestavení

Použijte Linux, Bash, JDK 21 a Android SDK s platformou 35 a Build Tools 35.0.0. Skript volá přímo kompilátor Javy, D8, AAPT, zipalign a apksigner. Gradle ani Android Studio ke kompilaci nepotřebujete.

## Příprava

Spusťte z kořene repozitáře. Upravte cestu k SDK podle svého počítače.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
```

## Podpis a sestavení

Při prvním sestavení si vytvořte vlastní klíč. Heslo i soubor klíče bezpečně zálohujte mimo repozitář. Při dalších sestaveních tento krok přeskočte.

```bash
umask 077
if [ ! -e signing.p12 ] && [ ! -e pass ]; then
  openssl rand -hex 32 > pass
  keytool -genkeypair -keystore signing.p12 -storetype PKCS12 \
    -storepass:file pass -keyalg RSA -alias tv -dname CN=MojeTV -validity 10000
fi
```

```bash
bash build.sh
"$BUILD_TOOLS/apksigner" verify --print-certs build/MojeTV.apk
```

Výsledkem je `build/MojeTV.apk`. Vlastní klíč znamená jiný podpis. Vlastní sestavení proto neaktualizuje publikované APK. Před případnou odinstalací obnovte původní domovskou obrazovku podle [návodu](../README.md#návrat-k-původní-obrazovce).

## Kde co upravit
- `Saver.java` obsahuje časovač, systémový DreamService, počasí a výběr města.

- `Main.java` obsahuje ovládání, kreslení obrazovky, dotazy na TV Provider a zpracování veřejné nabídky ČT. Třída Apps v souboru Apps.java převádí pozice viditelných dlaždic na identifikátory služeb. Při změně upravte společně balíčky, popisky, barvy a obsluhu výběru.
- `AndroidManifest.xml` registruje samostatnou aktivitu a alias HOME. Zde se nastavuje i verze APK.
- `res/drawable/tv.xml` obsahuje ikonu.

Po úpravách ověřte start bez oprávnění i s ním, pohyb mezi řádky, výběr pořadu, nabídku ČT, návrat z Nastavení tlačítkem Domů a start po restartu. Vyzkoušejte i výpadek sítě.

## Kontrola mezipaměti

Z kořene projektu spusťte test v JDK 21. Test v dočasné složce ověří limit 30 MB, pořadí vyřazení, opětovné načtení a odmítnutí prázdných či příliš velkých souborů.

```bash
mkdir -p build/test
javac -d build/test Apps.java PosterCache.java tests/CacheTest.java tests/AppsTest.java
java -ea -cp build/test cz.domaci.televize.AppsTest
java -ea -cp build/test cz.domaci.televize.CacheTest
```

Po prvním naplnění karet restartujte TV. V `adb logcat -d -s MojeTV:I` označuje `poster disk` úspěšné načtení z disku, `poster fetched` nové načtení a `network refresh` obnovu po změně sítě. Aplikace do těchto hlášení nevypisuje názvy pořadů ani adresy obrázků.

## Vydání aktualizace

Kontrolu a předání souboru instalátoru zajišťuje `Updates.java`. Pro vlastní distribuci změňte konstantu BASE na vlastní adresu HTTPS ještě před sestavením. Používejte stále stejný soukromý klíč, nezveřejňujte jej.

1. V manifestu zvyšte versionCode nad 11 a nastavte nový versionName (například 0.10). Kódy 4 a 5 jsou vyhrazené pro předchozí sestavení.
2. Sestavte APK, ověřte podpis a uložte výsledek pod novým názvem, například `apk/MojeTV-0.10.apk`. Předchozí soubor nepřepisujte.
3. Do .gitignore přidejte výjimku pro nový soubor, aktualizujte SHA256SUMS a nastavte v update.json shodné versionCode, versionName a sha256. Hash počítejte z podepsaného APK. Velikost APK má limit 16 MiB.
4. Publikujte všechny soubory jedním commitem do main. Ověřte stažení přes raw.githubusercontent.com a ruční kontrolu z televizoru. Změny se mohou v mezipaměti GitHubu projevit se zpožděním.
