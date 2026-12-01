# Robotsuz Simülasyon (FTC 24230)

Bilgisayarda, robot olmadan:
- şasiyi kumandayla sürebilir,
- POLLEN toplayıp HIVE'a atabilir, HIVE'ın devrilmesini görebilir,
- otonom path'lerini (atışlarla birlikte) çalıştırabilir,
- hepsini **AdvantageScope**'ta 2D/3D sahada canlı izleyebilir ve kaydedebilirsin.

Simülatör **gerçek Pedro Follower'ını** robottaki **Foresight katsayılarıyla** çalıştırır. Motorlar ve Pinpoint yerine bir fizik modeli kullanılır. Robottaki sürüş kodu (`TeleopDrive`) ve otonom path'leri (`AutoPaths`) simülatörle **aynı dosyalardan** gelir. Simde ne değiştirirsen robotta da aynı şekilde çalışır.

---

## Yapı

```
shared/   Robot + sim ORTAK kodu (saf Java, Android sınıfı YOK)
  PedroTuning.java   Foresight katsayıları (tek kaynak)
  TeleopDrive.java   Sürüş mantığı
  AutoPaths.java     Otonom path'leri
  DriverInput.java   Gamepad'in donanımdan bağımsız hâli
sim/      Sadece bilgisayarda çalışır, robota YÜKLENMEZ
  SimMain.java       Ana döngü
  SimConfig.java     Fizik/ayar sabitleri
  MecanumPhysics, SimDrivetrain, SimLocalizer, DesktopGamepad, log/
TeamCode/.../sim/
  RobotDriveTeleop   Robotta: "Drive (Sim ile ayni)"
  RobotExampleAuto   Robotta: "Ornek Otonom (Sim ile ayni)"
```

**Kural:** `shared/` içinde `HardwareMap`, `DcMotor`, `Gamepad`, `ElapsedTime` gibi FTC SDK sınıfları kullanılamaz. Kullanırsan simülatör derlenmez.

---

## İlk kurulum (bir kez)

1. **AdvantageScope**'u kur (26.x veya daha yeni).
2. Android Studio'da projeyi aç ve **Gradle Sync** yap.
3. Kumandayı (Xbox / PS4 / PS5) USB ya da Bluetooth ile bilgisayara bağla.

## Çalıştırma

Android Studio'nun alt kısmındaki **Terminal** sekmesinde (PowerShell'de başta `.\` gerekli):

```
.\gradlew.bat :sim:run                     (Windows)
./gradlew :sim:run                          (Mac / Linux)
```

Kumanda olmadan, sadece otonomu tekrar tekrar izlemek için:

```
.\gradlew.bat :sim:run --args="--auto"
```

Mavi ittifakla başlamak için: `--args="--alliance blue"`

Kapatmak için terminalde **Ctrl+C**.

## AdvantageScope'a bağlanma

1. Simülatör çalışırken AdvantageScope'ta **File > Connect to Simulator > RLOG Server**.
2. **+** ile bir **3D Field** (ya da 2D Field) sekmesi aç ve sağ alttan güncel FTC sahasını seç.
3. Soldaki listeden 3D sahaya sürükle (sürükledikten sonra tipini sağ tıkla / açılır menüden seç):

| Alan | 3D'de tipi | Ne gösterir |
|---|---|---|
| `Drive/Pose` | Robot | Robot |
| `Game/Pollen` | Sahanın Game Piece tipi varsa o, yoksa **Cone** (sarı) | POLLEN topları |
| `Game/NectarRed` / `Game/NectarBlue` | Cone (kırmızı / mavi) | NECTAR topları |
| `Shooter/PredictedArc` | **Trajectory** | RB basılıyken topun izleyeceği yay |
| `Hive/Red/Beam`, `Hive/Blue/Beam` | **Trajectory** | HIVE kolu: devrilince eğimi değişir |
| `Hive/Red/UpCell` | Cone | Yukarı bakan CELL |
| `Auto/FullRoute`, `Follower/CurrentPath` | Trajectory | Otonom rotası |

4. Bir **Line Graph** sekmesi aç: `Flywheel/RPM` + `Flywheel/TargetRPM` (flywheel tepkisi), `Score/Red`, `Hive/Red/UpCellWeight` (devrilmeye ne kadar kaldı).

Ayarlarını her seferinde yapmamak için AdvantageScope'ta **File > Export Layout** ile kaydet, sonra **Import Layout** ile aç.

**Robot sahada döndürülmüş görünüyorsa:** Pedro köşe orijinli, AdvantageScope'un FTC sahası ise merkez orijinli çalışıyor. `SimConfig.PEDRO_TO_FIELD_ROTATION_DEG` değerini 0, 90, 180 ve 270 arasında dene. Robotu ileri sürdüğünde sahada da ileri gidiyorsa doğru değeri bulmuşsun demektir.

## Kumanda

| Tuş | Görev |
|---|---|
| Sol çubuk | İleri/geri + yanlara |
| Sağ çubuk (X) | Dönüş |
| LB (basılı tut) | Yavaş mod |
| Back | Field-centric aç/kapa |
| Start | Field-centric için "ileri"yi şu anki yön yap |
| **RT** (basılı tut) | Intake: önündeki topu alır (en fazla 4) |
| **RB** (basılı tut) | Otomatik nişan + atış: robot kendi HIVE'ının yukarı bakan CELL'ine döner, RPM'i mesafeden seçer, hazır olunca atar. Sen kaymaya devam edebilirsin. |
| **X** | Robotun önüne 4 POLLEN bırak (antrenman) |
| **Y** | Robotu ve sahayı sıfırla |
| **A** | Sahayı sıfırla ve örnek otonomu başlat |
| **B** | Otonomu iptal et (çubuğu oynatmak da iptal eder) |
| D-pad sol / sağ | Kırmızı / mavi ittifak |

Çubuk yukarıyken robot geri gidiyorsa `SimConfig.INVERT_STICK_Y` değerini değiştir.

## Oyun modeli (BIOBUZZ)

**Kılavuzdan alınanlar:** POLLEN ~2.8", NECTAR ~3.6", 40 POLLEN + 8+8 NECTAR. HIVE sahanın ortasında, pivot 43.95" yukarıda, CELL ağzı ~20 x 12". Devrilme kalibrasyonu: 7 POLLEN devirmez, 8 POLLEN devirir; 3 NECTAR + 2 POLLEN devirmez, 3 NECTAR + 3 POLLEN devirir. Bundan **POLLEN = 1, NECTAR = 1.8, eşik = 8** ağırlık kuralı çıkarıldı. Her devrilme 20 puan, bir NECTAR açar. CELL'de kalan her eleman 2 puan.

**Varsayımlar** (kılavuzda net değil; `FieldConstants.java` ve `GameWorld.java`'da düzelt):
- Kırmızı HIVE solda, mavi sağda; kollar seyirci-arka yönünde; başta arka CELL yukarıda.
- Yukarı bakan CELL ağzı ~52" yükseklikte.
- POLLEN'lerin maç başı yerleri: dört köşede 3x3 öbek. LOADING ZONE'lar seyirci tarafı köşelerde.
- Devrilince aşağı dönen CELL'deki toplar sahaya dökülür.
- Toplar birbirine çarpmaz; robot gövdesi yerdeki topları iter; robot HIVE tabanına giremez.

**Shooter** (sabit açı, `RobotMechanisms.java`): 55° atış açısı, 15" yükseklik, çıkış hızı = 0.35 × tekerlek yüzey hızı. Mesafe→RPM tablosu (`shared/ShotCalculator.java`) bu modelden çıkarıldı. **Gerçek robotta atış yapıp tabloyu düzelt**, sonra `EXIT_EFFICIENCY`'yi simde aynı sonuçları verecek şekilde ayarla.

**Simden çıkan bir bulgu:** Feeder, flywheel hedefe 100 RPM yakın olunca topu verirse (robottaki `IsAtSetpoint` toleransı), ilk toplar CELL'in önüne kısa düşüyor. Simde tolerans 40 RPM. Bunu gerçek robotta da dene. Ayrıca 65"'ten yakın atışlar sabit açıda çok hassas, `MIN_SHOT_DISTANCE` bu yüzden 65.

## Kayıtlar

Her çalıştırma `sim/logs/sim_TARIH.rlog` dosyasına kaydedilir. Sonradan incelemek için AdvantageScope'ta **File > Open Log** ile açabilirsin.

## Simülasyonu gerçek robota yaklaştırmak

`SimConfig.java` içinde:
- `MAX_ANGULAR_VELOCITY`: robot tam güçte ne kadar hızlı dönüyor (rad/s)
- `DRIVE_TIME_CONSTANT`: hızlanma ne kadar ağır (büyük değer = daha ağır)
- `POSE_NOISE_INCHES`: Pinpoint gürültüsü (0 = kusursuz)

Maksimum hızlar ve doğal yavaşlama otomatik olarak `PedroTuning`'deki tuner sonuçlarından alınıyor.

## Robotta deneme

Aynı kod robotta iki OpMode olarak var:
- **Drive (Sim ile ayni)**: TeleOp
- **Ornek Otonom (Sim ile ayni)**: Otonom. **Önce robotu `AutoPaths.START` konumuna ve yönüne koy.**
