"""Lines of the later Mangekyou eyes, the loss setting, the serum and the Susanoo cut: adds what is missing to en_us/tr_tr (and renames Izanagi)."""
import json, os
L = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources/assets/naruto_shinobi_nations/lang")
N = "naruto_shinobi_nations."
J = {
 "kotoamatsukami": ("Kotoamatsukami", "For a minute the one you look at fights for you without ever knowing it.", "Baktığın kişi bir dakika boyunca farkında olmadan senin için savaşır."),
 "hinokagutsuchi": ("Hinokagutsuchi", "A crescent of black flame flies through everyone in its way and leaves Amaterasu burning behind it.", "Kara alevden bir hilal önündeki herkesin içinden geçer, arkasında Amaterasu bırakır."),
 "kagutsuchi": ("Kagutsuchi", "Seven spears of shaped black flame; whoever they hit burns with Amaterasu.", "Biçim verilmiş kara alevden yedi mızrak; değdiği kişi Amaterasu ile yanar."),
 "yasaka_magatama": ("Yasaka Magatama", "A rain of great chakra magatama falls where you look.", "Baktığın yere dev çakra magatamaları yağar."),
 "marked_weapons": (("Marked Weapons", "İşaretli Silahlar"), "Ten blades bearing your mark fly by your will, through the target and back again.", "İşaretini taşıyan on bıçak isteğinle uçar, hedefin içinden geçer ve geri döner."),
 "gravity_orbs": (("Gravity Orbs", "Çekim Küreleri"), "Three spheres pull everyone near them in, crush them and burst.", "Üç küre çevresindekileri içine çeker, ezer ve patlar."),
 "brothers_bond": (("Brother's Bond", "Kardeş Bağı"), "For a minute you take the deadly blow of an ally near you upon yourself.", "Bir dakika boyunca yakınındaki dostun ölümcül darbesini kendi üstüne alırsın."),
 "suppression": (("Suppression", "Bastırma"), "Enemies around you kneel for eight seconds: no step, no blow, no jutsu.", "Çevrendeki düşmanlar sekiz saniye diz çöker: yürüyemez, vuramaz, jutsu yapamaz."),
 "izanami": ("Izanami", "The one you look at lives the same five seconds again and again; only the wounds stay.", "Baktığın kişi aynı beş saniyeyi tekrar tekrar yaşar; yalnız yaraları kalır."),
 "foresight": (("Foresight", "Öngörü"), "For six seconds you see every attack coming and dodge it.", "Altı saniye boyunca her saldırıyı önceden görür ve kaçınırsın."),
 "eye_lightning": (("Eye Lightning", "Göz Şimşeği"), "Twelve quick bolts strike where you look; each explodes and does eight times the damage of common lightning.", "Baktığın yere on iki hızlı şimşek düşer; her biri patlar ve normal şimşeğin sekiz katı hasar verir."),
 "blood_wrath": (("Blood Wrath", "Kan Öfkesi"), "For 30 seconds the less health you have the harder you hit, up to three times, and a quarter of the damage you deal heals you.", "30 saniye boyunca canın azaldıkça üç kata kadar sert vurursun ve verdiğin hasarın dörtte biri seni iyileştirir."),
 "quell": (("Quelling Eye", "Söndüren Göz"), "Puts out every running jutsu of everyone else around you.", "Çevrendeki herkesin çalışan jutsularını söndürür."),
}
new = ({}, {})
def add(k, en, tr): new[0][k] = en; new[1][k] = tr
for k, (name, en, tr) in J.items():
    a, b = name if isinstance(name, tuple) else (name, name)
    for key in (f"item.{N}uchiha_{k}_jutsu", f"jutsu.{N}uchiha_{k}.name"): add(key, "Mangekyou: " + a, "Mangekyou: " + b)
    add(f"jutsu.{N}uchiha_{k}.description", en, tr)
for u, o in dict(shisui="Shisui", izuna="Izuna", fugaku="Fugaku", indra="Indra", shin="Shin", sarada="Sarada", naori="Naori", naka="Naka", rai="Rai", baru="Baru", hagoromo="Hagoromo Uchiha").items():
    add(f"mangekyou_type.{N}{u}", o + "'s Mangekyou Sharingan", o + "'s Mangekyou Sharingan")
M = f"text.{N}message."
add(M + "mangekyou.kotoamatsukami", "%s now fights for you and does not know it.", "%s artık senin için savaşıyor ve bunu bilmiyor.")
add(M + "mangekyou.kneel", "You cannot stand before these eyes.", "Bu gözlerin önünde ayakta duramıyorsun.")
add(M + "mangekyou.bond_took", "You took the deadly blow meant for %s.", "%s için gelen ölümcül darbeyi sen aldın.")
add(M + "mangekyou.quelled", "Your jutsu went out.", "Jutsuların söndü.")
add(M + "mangekyou.loss", "Your eyes weep blood", "Gözlerin kan ağlıyor")
add(M + "mangekyou.loss_woke", "%1$s is dead. The pain woke %2$s.", "%1$s öldü. Bu acı sende bir göz uyandırdı: %2$s")
add(M + "mangekyou.only_by_loss", "In this world the Mangekyou cannot be bought. It wakes when an animal you tamed at least 10 days ago dies.", "Bu dünyada Mangekyou satın alınamaz. En az 10 gün önce evcilleştirdiğin bir hayvan ölünce uyanır.")
add(M + "alchemy.needs_sharingan", "This serum needs a body that already has the Sharingan.", "Bu serum için bedende önce Sharingan olmalı.")
add(M + "alchemy.new_eye", "A new eye opened: %s", "Yeni bir göz açıldı: %s")
add(f"item.{N}dna_serum.mangekyou", "Mangekyou Serum", "Mangekyou Serumu")
add(f"text.{N}alchemy.recipe.mangekyou_serum", "Mangekyou Serum (Master)", "Mangekyou Serumu (Usta)")
add(f"text.{N}alchemy.riddle.mangekyou_serum", "An Uchiha essence, the blood of an Uchiha legend, a Mutagen, an ender eye and the catalyst. It opens an eye that was never yours, and may change the body too.",
    "Bir Uchiha özü, bir Uchiha efsanesinin kanı, Mutajen, ender gözü ve katalizör. Senin olmayan bir gözü açar, bedeni de değiştirebilir.")
P = f"screen.{N}performance."
add(P + "mountain_cut", "Mountain cut", "Dağ kesişi")
add(P + "mountain_cut.hint", "On: the complete Susanoo's Ctrl + left click splits the land for good and the Susanoo's arrows leave craters. Off: they only wound.", "Açık: tam Susanoo'nun Ctrl + sol tık kesişi araziyi kalıcı yarar, Susanoo oku krater açar. Kapalı: yalnız hasar verirler.")
T = f"text.{N}tooltip.next_unlock."
add(T + "by_loss", "Next unlock: %s cannot be bought in this world.", "Sonraki kilit açma: %s bu dünyada satın alınamaz.")
add(T + "by_loss_how", "It wakes when an animal you tamed at least 10 days ago dies.", "En az 10 gün önce evcilleştirdiğin bir hayvan ölünce uyanır.")
add(P + "mangekyou_loss", "Eye by loss", "Kayıpla göz")
add(P + "mangekyou_loss.hint", "On: the Mangekyou cannot be bought with JP; it wakes when an animal tamed 10 or more days ago dies, once per player.", "Açık: Mangekyou JP ile alınamaz; en az 10 gün önce evcilleştirilen bir hayvan ölünce uyanır, oyuncu başına bir kez.")
for lang, extra in zip(("en_us", "tr_tr"), new):
    f = os.path.join(L, lang + ".json"); s = open(f, encoding="utf8", newline="").read(); nl = "\r\n" if "\r\n" in s else "\n"
    s = s.replace('"Mangekyou: Izanagi"', '"Uchiha: Izanagi"'); have = json.loads(s)
    rows = [f"  {json.dumps(a)}: {json.dumps(b, ensure_ascii=False)}" for a, b in extra.items() if a not in have]
    if rows: s = s.rstrip()[:-1].rstrip() + "," + nl + ("," + nl).join(rows) + nl + "}" + nl
    json.loads(s); open(f, "w", encoding="utf8", newline="").write(s); print(lang, len(rows))
