# Avatar v3 — Blockbench / GeckoLib (26 Ekim 2026)

Kullanıcı isteği: Susanoo 1–6 ve Wood Human'ı eski modelleri kullanmadan, Blockbench ile sıfırdan yapmak. Susanoo her Mangekyou türü için aynı tasarım, yalnız farklı renk.

## İçerik

- `susanoo_1..6.bbmodel`, `wood_human.bbmodel`: Düzenlenebilir GeckoLib projeleri. Geometri, UV, Sasuke/odun dokusu ve 12 animasyon klibi (v4'te `run` eklendi) dosyanın içinde.
- `wood_human_dragon.bbmodel`: Wood Human'ın uçan/saran ejderhası. `head` (+`jaw`) ve `segment` kemikleri; renderer gövde parçasını yol boyunca tekrar çizer (`WoodHumanDragonRenderer`).
- `textures/`: Runtime dokularının kopyaları. Susanoo için `susanoo_<kademe>_<sasuke|itachi|madara|obito>.png`, ayrıca `wood_human.png`.
- `generated/*.geometry-batch.json`: Üreticinin çıkardığı ham grup/küp listesi.
- `previews/`: Blockbench önizleme görüntüleri. Bunlar Minecraft ekran görüntüsü değil.
- `tools/`: Bütün modelleri yeniden üreten betikler.

## Tasarım

| Kademe | Siluet |
|---|---|
| 1 | Omurga, öne kıvrılan pençe uçlu 5 çift kaburga, köprücük/kürek kemikleri, omuz alevleri |
| 2 | Kafes + öfkeli kafatası (hareketli çene, parlayan gözler) + parmaklı iskelet kollar |
| 3 | Kaslı gövde, kaslı kollar, tek boynuzlu oni yüzü, belden akan çakra alevi (bacak yok) |
| 4 | 3'ün üstüne samuray zırhı: göğüs levhaları, katmanlı omuzluklar, hilal tepelikli miğfer, kol koruyucuları, zırh etekleri |
| 5 | Bacaklı tam zırhlı savaşçı; her elde katana (kabza yumruğun içinde, uç öne-yukarı, hafif dışa açık) |
| 6 | 5 + tengu maskesi (uzun burun), alın/göğüs taşı, yelpaze kanatlar (`wing_*`, `wing_tip_*`), çakra pelerini |
| Wood Human | Yaklaşık 2:1 ahşap dev. Damarlı ahşap, düz üstlü burun platformu (`pilot_seat`, y 103.3, z -21), sol omza sarılı pullu ahşap ejderha (`shoulder_dragon`) |

Kademe 5–6 dikeyde 1.3 kat uzatıldı (`TALL`). Kafa orantısı korundu. Model 128 birim = varlık yüksekliği ölçeğiyle çizilir, yani 5–6 hitbox'tan yaklaşık %30 uzun görünür.

Renkler (`paint_textures.py PALETTES`): Sasuke mor, Itachi kırmızı-turuncu, Madara mavi, Obito camgöbeği. Her piksel kararı küp adına göre tohumlanır; dört varyant aynı desen, yalnız renk rampası farklı.

## Kurallar (runtime sözleşmesi)

- Kemik adları: `root, chest, head, arm_*, forearm_*, hand_*, leg_*, shin_*, wing_*, wing_tip_*, sword_*, skirt_*, flame_*, rib_*`.
- Sunucu yumruk temas noktası `hand_<taraf>` kemiğinin ilk küpünün merkezi (`AvatarKinematics`). Saldırı klibi 0.6 sn, temas 0.3 sn.
- `sword_left/right`, `hand_left/right` kemiğinin çocuğudur. Her animasyonda kılıç elle birlikte hareket eder. `AvatarRulesRegressionTest` bunu denetler.
- Wood Human kökü hiçbir klipte dönmez; göğüs eğilmesi/zıplaması 0.15 ile kısılır ve göğüs dönüşünü kafa karşı yönde iptal eder, böylece burundaki sürücü kaymaz (`woodPilotRootDoesNotMoveAcrossClips` GameTest'i).
- `anim.py` v4: döngüler yalnız tam periyot frekansı kullanır; `self_check` kemik adlarını, sonluluğu ve döngü dikişini denetler. Konum kanalı yalnız Y (kök zıplaması).
- Animasyon dosyası X/Y dönüşleri Blockbench editör görünümüne göre ters işaretlidir (Bedrock kuralı). `anim.py export()` bunu çevirir.
- `avatar_data/metrics.json`, `gen_metrics.py` ile geo dosyalarından üretilir. El ile düzenleme.

## Yeniden üretme

Gerekenler:
- Blockbench 5.2.x, `--remote-debugging-port=9333` ile açık ve bir GeckoLib projesi açık.
- `Documents\Blockbench Plugins\blockbench_mcp.js` eklentisi yüklü. Adresi 127.0.0.1:39741, token `dev-local-secret`.
- Python + Pillow, Node 18+.

```bash
cd assets-source/avatars/blockbench-v3/tools
./build_all.sh                 # sekizini sırayla (7 avatar + ejderha): geometri → UV → doku (tüm paletler) → animasyon → geo/bbmodel → metrics
./build_all.sh susanoo_5       # tek model
./posesheet.sh out.png iso right_punch@0.14 right_punch@0.3   # poz karelerini incele
```

Çıktılar doğrudan `src/main/resources/assets/naruto_shinobi_nations/{geo,animations}/avatars/`, `textures/entity/avatars/` ve `avatar_data/metrics.json` dosyalarına yazılır. Aynı girdiyle yeniden derleme byte düzeyinde aynı geo ve doku verir (26 Ekim'de doğrulandı).
