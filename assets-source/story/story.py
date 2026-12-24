"""The story "Unutulan Shinobi" (HIKAYE_UNUTULAN_SHINOBI.md): every scene, line and choice in one place.

Run: python assets-source/story/story.py <project root>
Writes src/main/resources/data/naruto_shinobi_nations/story/scenes.json (read by StoryScenes.java) and puts every
line into the Turkish and English lang files as text.naruto_shinobi_nations.story.* (old story keys are replaced).

A scene: who speaks each line (narrator, whisper, you, hana, raijin, guard_<village>), its choices (each with a
next scene and things it does), "do" (run when the scene is shown), "after" and "next" (when a scene without
choices is read to the end). Line text may hold %name% (the name the player gave). A line with cut=True cuts the
page before it off half-written: Fısıltı breaking in.
"""
import json
import os
import sys

S = {}
NOTES_TR, NOTES_EN = {}, {}


def scene(sid, lines, choices=None, next=None, do=None, after=None, mode="normal", music="", timer=0, default=""):
    S[sid] = dict(lines=lines, choices=choices or [], next=next or "", do=do or [], after=after or [], mode=mode,
                  music=music, timer=timer, default=default)


def L(who, tr, en, cut=False, *, key=None):
    return dict(who=who, tr=tr, en=en, cut=cut, key=key)


def C(cid, tr, en, next="", do=None, remember=False, cond=""):
    return dict(id=cid, tr=tr, en=en, next=next, do=do or [], remember=remember, cond=cond)


# ------------------------------------------------------------------ the start: the armband asks

scene("start_ask", [
    L("narrator", "Kol bandının üstündeki kırmızı mühür, tenine değdiği anda ısınıyor.",
      "The red seal on the armband warms the moment it touches your skin."),
    L("narrator", "Hafızanın ötesinde bir hikaye var. Onu yaşamak ister misin?",
      "There is a story beyond your memory. Do you want to live it?"),
], choices=[
    C("story", "Hikayeyle başla", "Begin with the story", do=["begin"]),
    C("free", "Serbest oyna", "Play freely", do=["free"]),
])

# ------------------------------------------------------------------ chapter 0: the waking

scene("ch0_wake", [
    L("narrator", "Karanlık. Sonra damlayan su sesi. Taş, sırtına soğuk soğuk değiyor.",
      "Darkness. Then the sound of dripping water. Stone, cold against your back."),
    L("narrator", "Gözlerini açıyorsun. Bir mağaradasın. Nasıl geldiğini, kim olduğunu... hiçbir şeyi hatırlamıyorsun.",
      "You open your eyes. A cave. How you came here, who you are... you remember nothing."),
    L("narrator", "Sol kolunda kırmızı bir mühür yanıp sönüyor. Kalbinle aynı ritimde.",
      "A red seal pulses on your left arm. In time with your heart."),
    L("whisper", "Günaydın. Ya da iyi geceler. İkisini de bilmiyorsun, değil mi?",
      "Good morning. Or good night. You know neither, do you?"),
    L("whisper", "Korkma. Ben senin... şey... nasıl desem... senin en küçük",
      "Don't be afraid. I am your... well... how to put it... your littlest"),
    L("whisper", "Neyse. Sonra konuşuruz. Biri geliyor.", "Never mind. Later. Someone is coming.", cut=True),
], music="cave", after=["spawn_hana", "stage:ch0_hana", "objective:talk_hana"])

scene("ch0_hana", [
    L("hana", "Kımıldama! ...Tamam, tamam. Silahım yok. Sen yaralı mısın?",
      "Don't move! ...All right, all right. I'm unarmed. Are you hurt?"),
    L("hana", "Ot toplarken yağmura yakalandım, buraya sığındım. Seni de şu taşın üstünde buldum. Ne zamandır buradasın?",
      "I was caught in the rain gathering herbs and took shelter here. And I found you on that stone. How long have you been here?"),
    L("narrator", "Cevap vermek istiyorsun ama aklında tek bir kelime yok.",
      "You want to answer, but there is not a single word in your head."),
    L("hana", "Adın ne bari?", "Your name, at least?"),
], choices=[
    C("own", "Adım... %name%.", "My name is... %name%.", next="ch0_hana2", do=["name:own"]),
    C("lost", "Bilmiyorum.", "I don't know.", next="ch0_hana2", do=["name:lost"]),
    C("seal", "(Sus ve koluna bak)", "(Say nothing, look at your arm)", next="ch0_hana2", do=["name:lost", "flag:showed_seal"]),
], music="cave")

scene("ch0_hana2", [
    L("hana", "%name%... Tamam. Ben Hana. Hana Kurogane. Gezgin bir şifacıyım; köyden köye ot toplar, yara sararım.",
      "%name%... All right. I'm Hana. Hana Kurogane. A wandering healer; I gather herbs and bind wounds, village to village."),
    L("you", "Teşekkür ederim, Hana. Hiçbir şey hatırlamıyorum. Gözlerimi açtım ve buradaydım.", "Thank you, Hana. I remember nothing. I opened my eyes and I was here.", key="you_1"),
    L("hana", "O kolundaki şey... Hiç böyle bir mühür görmedim. Kanıyor mu? Hayır... ışık saçıyor.",
      "That thing on your arm... I've never seen a seal like it. Is it bleeding? No... it's glowing."),
    L("hana", "Bir de yüzün... Yara izi yok ama tuhaf. Sanki sana ait değilmiş gibi duruyor. Neyse, boş ver.",
      "And your face... no scar, but strange. As if it didn't belong to you. Never mind."),
    L("whisper", "Haklı. Bu yüz senin değil. Ama bunu ona söyleme; insanlar korktukları şeyi yakarlar.",
      "She's right. This face isn't yours. But don't tell her; people burn what they fear."),
    L("hana", "Buradan çıkalım. Dışarıda bir kavşak var; beş köyün yolu orada ayrılır. Belki köylerde o mührü tanıyan biri çıkar.",
      "Let's get out of here. There's a crossroads outside; the roads to the five villages part there. Maybe someone in the villages knows that seal."),
], music="cave", after=["stage:ch0_exit", "objective:leave_cave", "hana_follow"])

scene("ch0_ambush", [
    L("narrator", "Mağaradan çıkar çıkmaz bir kunai yanağını sıyırıp geçiyor.",
      "The moment you step out of the cave a kunai grazes your cheek."),
    L("narrator", "Ağaçların arasından bir ninja çıkıyor. Tek kelime etmiyor. Gözleri sende; yorgun, aç ve nefret dolu.",
      "A shinobi steps out from the trees. He says not a word. His eyes are on you; tired, hungry and full of hate."),
    L("narrator", "Sanki seni uzun zamandır bekliyormuş gibi.", "As if he had been waiting for you a long time."),
    L("hana", "Arkamda kal! ...Hayır, dur. Sen dövüşebilirsin. Ellerin hatırlıyor, görüyorum.",
      "Stay behind me! ...No, wait. You can fight. Your hands remember, I can see it."),
    L("whisper", "Haklı. Ellerin hatırlıyor. Bırak da onlar konuşsun.",
      "She's right. Your hands remember. Let them do the talking."),
], music="tension", after=["spawn_raijin", "stage:ch0_fight", "objective:defeat_raijin"])

scene("ch0_hana_saves", [
    L("hana", "Yeter!", "Enough!"),
    L("narrator", "Hana'nın avucundan yeşil bir ışık yayılıyor; yaraların kapanıyor.",
      "A green light spreads from Hana's palm; your wounds close."),
    L("hana", "Bir kez daha düşersen seni taşıyamam. Dikkat et!", "Fall again and I can't carry you. Careful!"),
], music="tension")

scene("ch0_raijin_down", [
    L("narrator", "Ninja dizlerinin üstüne çöküyor. Nefes nefese, elleri titriyor.",
      "The shinobi drops to his knees, gasping, his hands shaking."),
    L("narrator", "Sana bakıyor. Bir şey söyleyecek gibi oluyor, sonra dişlerini sıkıp susuyor.",
      "He looks at you. He seems about to say something, then clenches his teeth and stays silent."),
    L("whisper", "Bitir onu. Sana yeniden zarar vermesine izin verme. Seni korumaya çalışıyorum.", "Finish him. Don't let him hurt you again. I'm trying to protect you."),
    L("hana", "Yapma. O artık savunmasız.", "Don't. He's defenceless now."),
], choices=[
    C("spare", "Bağışla", "Spare him", next="ch0_spared", do=["light:1", "flag:raijin_spared", "raijin_flee"], remember=True),
    C("kill", "Bitir", "Finish him", next="ch0_killed", do=["shadow:1", "flag:raijin_killed", "raijin_kill"], remember=True),
    C("ask", "Kimsin sen? Konuş!", "Who are you? Talk!", next="ch0_asked", do=["flag:raijin_asked", "raijin_flee"], remember=True),
], music="tension", timer=12, default="kill")

scene("ch0_spared", [
    L("narrator", "Ninja bir süre sana bakıyor. Gözlerindeki nefret bir an şaşkınlığa dönüyor. Hiçbir şey söylemiyor.",
      "The shinobi stares at you a while. For a moment the hate in his eyes turns to bewilderment. He says nothing."),
    L("narrator", "Sonra ağaçların arasında kayboluyor.", "Then he vanishes among the trees."),
    L("hana", "Doğru olanı yaptın. Sanırım.", "You did the right thing. I think."),
    L("you", "Bilmiyorum. Ama içimden bir şey beni durdurdu.", "I don't know. But something inside me stopped me.", key="you_1"),
    L("whisper", "Pişman olacaksın. Ama belki bu sefer değil.", "You'll regret it. But maybe not this time."),
], next="ch0_camp")

scene("ch0_killed", [
    L("narrator", "Ninja yere yığılıyor. Kolundaki mühür bir anlığına sıcak bir nabız atıyor, sanki hoşuna gitmiş gibi.",
      "The shinobi crumples. The seal on your arm gives one warm pulse, as if it liked that."),
    L("hana", "...Bunu yapmak zorunda değildin.", "...You didn't have to do that."),
    L("you", "O saldırdı. Ben... ellerim kendiliğinden hareket etti.", "He attacked. I... my hands moved on their own.", key="you_1"),
    L("whisper", "Zorundaydın. Hatırlayınca anlayacaksın.", "You did. You'll understand when you remember."),
], next="ch0_camp")

scene("ch0_asked", [
    L("narrator", "Ninja cevap vermiyor. Yalnızca yere tükürüyor ve gözlerini senden ayırmıyor.",
      "The shinobi doesn't answer. He only spits on the ground and keeps his eyes on you."),
    L("narrator", "Bir duman bombası patlıyor. Duman dağıldığında ninja gitmiş.",
      "A smoke bomb bursts. When it clears, he is gone."),
    L("hana", "Kimdi o? Neden tek kelime etmedi?", "Who was that? Why didn't he say a word?"),
    L("you", "Bilmiyorum. Ama gözlerinde öfkeden çok yas vardı.", "I don't know. But there was more grief than anger in his eyes.", key="you_1"),
    L("whisper", "Kim bilir. Dünya seni sevmeyen insanlarla dolu. Neyse ki ben varım.", "Who knows. The world is full of people who don't love you. Luckily you have me."),
], next="ch0_camp")

scene("ch0_end", [
    L("hana", "Kavşak şu yönde. Şimdilik yanında geleceğim. Ama bir şey söyleyeyim, %name%: o adam sana seni tanıyormuş gibi baktı.",
      "The crossroads is that way. I'll come with you, for now. But let me say one thing, %name%: that man looked at you as if he knew you."),
    L("you", "Neden benimle geliyorsun? Beni tanımıyorsun bile.", "Why are you coming with me? You don't even know me.", key="you_why"),
    L("hana", "Gidecek bir yerim kalmadı. Köyüm savaşta yandı; o günden beri yollardayım.",
      "I have nowhere left to go. My village burned in the war; I've been on the roads ever since."),
    L("hana", "Bu yollarda tek başına yürüyen bir şifacı uzun yaşamaz, bugün gördün. İki kişi daha güvenli. Hem sen de yalnız kalmamalısın.",
      "A healer walking these roads alone doesn't live long, you saw that today. Two are safer. And you shouldn't be alone either."),
    L("hana", "Al, bu benim haritam. Beş köyün de yeri üstünde; nereye gideceğimize sen karar ver, yolu yürüyerek buluruz.",
      "Here, this is my map. All five villages are on it; you decide where we go, and we'll find the way on foot."),
    L("you", "Sağ ol, Hana. Sen olmasan o mağaradan çıkamazdım bile.", "Thanks, Hana. Without you I wouldn't even have made it out of that cave.", key="you_1"),
    L("narrator", "(Hana'nın Haritası'na sağ tıklarsan büyük harita açılır: hikayenin seni beklediği yerler işaretli.)",
      "(Right-click Hana's Map to open the big map: the places the story waits for you are marked.)"),
], music="explore", after=["stage:ch1_road", "objective:crossroads", "give_map", "goal:wait|400|ch1_kunai"])

# ------------------------------------------------------------------ chapter 1: five roads

scene("ch1_crossroads", [
    L("narrator", "Taş bir direk. Üstüne beş yön, beş köy adı oyulmuş. Altıncı bir ad daha var; birisi onu bıçakla kazıyıp silmiş.",
      "A stone post. Five directions, five village names carved into it. There is a sixth name too; someone scraped it away with a knife."),
    L("hana", "Yaprak, Kum, Sis, Bulut, Taş. Hangisine gidersek gidelim, birinin o mühür hakkında bir şey bilmesi lazım.",
      "Leaf, Sand, Mist, Cloud, Stone. Wherever we go, someone must know something about that seal."),
    L("whisper", "Hangisinde bir ölü gömdüğümüzü merak ediyor musun? Ben ediyorum.",
      "Do you wonder in which one we buried someone? I do."),
    L("hana", "Seç. Ben peşindeyim.", "Choose. I'm right behind you."),
], choices=[
    C("leaf", "Yaprak Köyü", "The Leaf", next="ch1_chosen", do=["travel:leaf"]),
    C("sand", "Kum Köyü", "The Sand", next="ch1_chosen", do=["travel:sand"]),
    C("mist", "Sis Köyü", "The Mist", next="ch1_chosen", do=["travel:mist"]),
    C("cloud", "Bulut Köyü", "The Cloud", next="ch1_chosen", do=["travel:cloud"]),
    C("stone", "Taş Köyü", "The Stone", next="ch1_chosen", do=["travel:stone"]),
], music="explore")

scene("ch1_chosen", [
    L("hana", "Uzun bir yol. Kolunu tutup duruyorsun. O mühür acıtıyor mu?",
      "A long road. You keep holding your arm. Does that seal hurt?"),
    L("you", "Acıtmıyor. Ama ısınıyor... sanki beni bir yere çağırıyor.", "It doesn't hurt. But it's getting warm... as if it were calling me somewhere.", key="you_1"),
    L("narrator", "(Haritada köy işaretli. Yaklaştıkça kolundaki mühür ısınır.)",
      "(The village is marked on the map. The seal on your arm warms as you get closer.)"),
], music="explore", after=["stage:ch1_travel", "objective:travel", "if:seen:ch1_kunai>goal:wait|700|ch1_cart"])

# ------------------------------------------------------------------ arriving at a village: its Kage and the blue light
# How it hangs together: the night the player woke, a pale blue light began to burn by every village, where no one
# can reach it. Nobody knows who made the seal or who the player is (their face is not their own, so no one can
# recognise them). A Kage sees the seal, knows only its KIND from an old archive scroll and does not trust them; the
# Kage knows nothing of a bond with the light. The Whisper feels the light and pulls them there: that marks the map.

KAGES = {
    "leaf": dict(
        arrive=("Kakashi seni köyün ortasına, Hokage'nin yanına götürüyor. Hokage elindeki kâğıtlardan başını kaldırıp sana uzun uzun bakıyor.",
                "Kakashi leads you to the heart of the village, to the Hokage. She looks up from the papers in her hand and studies you for a long time."),
        seal=("Bu işareti yalnız bir kez gördüm: arşivdeki çok eski bir parşömende. Yasak bir mühür türü. İnsanın anılarını kilitler. Kimin yaptığını kimse bilmez; bu mühürleri yapanlar iz bırakmaz.",
              "I have seen this mark only once: on a very old scroll in our archive. A forbidden kind of seal. It locks a person's memories. No one knows who made it; those who make such seals leave no trace."),
        light=("Hokage hiçbir şey bilmiyor. Ama ben biliyorum. Hissediyor musun? Köyün doğusunda, eski mezarlıkta bir şey yanıyor. Ve seni çağırıyor.",
               "The Hokage knows nothing. But I do. Do you feel it? East of the village, in the old graveyard, something is burning. And it's calling you.")),
    "sand": dict(
        arrive=("Temari seni köyün ortasına götürüyor. Kazekage kollarını kavuşturmuş, köyünü seyrediyor. Dönüp önce koluna, sonra yüzüne bakıyor.",
                "Temari leads you to the heart of the village. The Kazekage stands with his arms folded, watching over his people. He turns and looks first at your arm, then at your face."),
        seal=("Kolundaki işaret bir hafıza mührü. Büyükannem böyle mühürlerden söz ederdi: insan kendi geçmişini kilitler ve anahtarını saklar. Kim yaptıysa adını hiçbir yere yazmamış.",
              "The mark on your arm is a memory seal. My grandmother spoke of such seals: a person locks their own past and hides the key. Whoever made this wrote their name nowhere."),
        light=("Kuzeye bak. Yanmış bir kukla atölyesinin külleri arasında mavi bir şey yanıyor. Kokusunu hatırlıyor gibiyim.",
               "Look north. Among the ashes of a burnt puppet workshop something blue is burning. I think I remember the smell.")),
    "mist": dict(
        arrive=("Ao iki adım önden gidip geldiğini haber veriyor. Mizukage sana dönüyor. Gülümsüyor, ama gözlerini kolundan ayırmıyor.",
                "Ao goes two steps ahead to announce you. The Mizukage turns to you. She smiles, but her eyes never leave your arm."),
        seal=("Bu bir hafıza mührü. Kanlı Sis günlerinde bazı ninjalar sırlarını böyle saklardı. Ama bu mühür onlardan daha eski ve daha ustaca. Kimin elinden çıktığını bilen kalmadı.",
              "This is a memory seal. In the days of the Bloody Mist some shinobi hid their secrets this way. But this seal is older and finer than theirs. No one is left who knows whose hand made it."),
        light=("Batıda, eski iskelede, sisin içinde mavi bir ışık titriyor. Orada biri hâlâ bekliyor. Gidip bakmalısın.",
               "To the west, on the old pier, a blue light flickers in the mist. Someone is still waiting there. You should go and see.")),
    "cloud": dict(
        arrive=("Darui seni götürürken esniyor. Raikage bir elinde halter, öbüründe bir rapor tutuyor. Kolunu görünce ikisini de bırakıyor; yer sarsılıyor.",
                "Darui yawns as he leads you on. The Raikage holds a dumbbell in one hand and a report in the other. Seeing your arm he drops both; the ground shakes."),
        seal=("Laf kalabalığı sevmem: kolundaki şey bir hafıza mührü. Yasak. Kim yaptıysa çok iyi ninjaymış ve kimseye görünmemiş.",
              "I don't like long talk: the thing on your arm is a memory seal. Forbidden. Whoever made it was a very good shinobi and let no one see them."),
        light=("Güneyde, rüzgâr kayasının dibinde, eski hapishanenin duvarına bakan yerde bir ışık yanıyor. Bu dünyada ne çok kapı kapanmış, değil mi?",
               "To the south, at the foot of the wind rock, where it faces the old prison wall, a light is burning. So many doors have been shut in this world, haven't they?")),
    "stone": dict(
        arrive=("Kurotsuchi \"Dede, misafir!\" diye seslenip seni öne itiyor. Tsuchikage yerden bir karış yukarıda süzülüyor. Belini tutarak alçalıyor ve kolundaki mühre eğiliyor.",
                "Kurotsuchi calls \"Grandpa, visitors!\" and pushes you forward. The Tsuchikage is floating a hand's breadth above the ground. Holding his back he sinks down and bends over the seal on your arm."),
        seal=("Hafıza mührü. Toprağın katmanları gibi: üstte bugün, altta gömülü olan dün. Biri dününü kendi elleriyle gömmüş. Kim olduğunu toprak bile söylemiyor.",
              "A memory seal. Like the layers of the earth: today on top, yesterday buried beneath. Someone buried their yesterday with their own hands. Not even the earth says who."),
        light=("Doğudaki yıkık köprünün başında bir ışık yanıyor. Köprüler yıkılır. Bazen insanın iyileşmeden önce neyin yıkıldığını görmesi gerekir.",
               "At the head of the broken bridge to the east a light is burning. Bridges fall. Sometimes one must see what fell before one can heal.")),
}
# each Kage in their own voice (key "5b": the old shared line's voice and translations don't fit any more)
DOUBT = {
    "leaf": ("Kim olduğunu bilmiyorum, ben de sana güveniyormuş gibi yapmayacağım. Köyde dolaşabilirsin. Kumar borcun çıkarsa da bana gelme.",
             "I don't know who you are, and I won't pretend to trust you. You may walk around the village. And if you run up gambling debts, don't come to me."),
    "sand": ("Bir zamanlar bu köyde bana da kimse güvenmezdi. Kapımız sana açık. Ama kum her yerde ve ben kumun duyduğunu duyarım.",
             "There was a time no one in this village trusted me either. Our door is open to you. But the sand is everywhere, and I hear what the sand hears."),
    "mist": ("Çok sır saklanmış bir köydeyiz; bir tanesinin daha kapımdan girmesi beni sevindirmiyor. Gezebilirsin, tatlım. Ama yalnız gezdiğini sanma.",
             "This village has kept too many secrets; I'm not pleased to see one more walk through my door. You may look around, dear. Just don't imagine you're doing it alone."),
    "cloud": ("Sana güvenmiyorum! Bunu yüzüne söylüyorum ki sonra şaşırma. Köyde gez. Sorun çıkarırsan bana gelmene gerek kalmaz, ben sana gelirim!",
              "I don't trust you! I say it to your face so you won't be surprised later. Walk around the village. Cause trouble and you won't need to come to me, I'll come to you!"),
    "stone": ("Bu yaşa kadar her yabancıya güvenseydim bu yaşa gelemezdim. Gez bakalım. Ama Kurotsuchi'nin gözü üstünde olacak, benimki de onun üstünde.",
              "If I'd trusted every stranger I wouldn't have reached this age. Go on, look around. But Kurotsuchi will have an eye on you, and I'll have one on her."),
}
GREET = {   # the player's greeting and Hana's word for them: not the same speech in five offices
    "leaf": (("Saygılarımı sunarım, efendim. Vaktinizi aldığım için affedin; size bir şey sormaya geldik.", "My respects, my lady. Forgive me for taking your time; we came to ask you something."),
             ("Arkadaşımın kolundaki şu mühür... Onu tanıyan biri var mı diye köy köy dolaşıyoruz. Kendisi hiçbir şey hatırlamıyor.",
              "This seal on my friend's arm... We're going village to village to find someone who knows it. They remember nothing themselves.")),
    "sand": (("Bizi kabul ettiğiniz için teşekkür ederim, Kazekage. Uzun kalmayacağız.", "Thank you for seeing us, Kazekage. We won't stay long."),
             ("Adını bile bilmeden uyandı. Elimizdeki tek ipucu kolundaki mühür.", "They woke without even knowing their own name. The seal on their arm is the only clue we have.")),
    "mist": (("Mizukage, böyle habersiz geldiğimiz için kusura bakmayın.", "Mizukage, forgive us for coming unannounced."),
             ("Ben şifacıyım; yara dikerim, kırık bağlarım. Ama bu mührün ne olduğunu çözemedim. Belki siz bilirsiniz.",
              "I'm a healer; I stitch wounds and set bones. But I can't make out what this seal is. Perhaps you can.")),
    "cloud": (("Raikage. Kısa keseceğim: kolumda ne olduğunu bilmiyorum, bilen birini arıyorum.", "Raikage. I'll be brief: I don't know what's on my arm, and I'm looking for someone who does."),
              ("Geçmişini hatırlamıyor. Mühür de uyandığından beri kolunda.", "They don't remember their past. The seal has been there since they woke.")),
    "stone": (("Tsuchikage, sizin görmediğiniz mühür yoktur dediler.", "Tsuchikage, they say there's no seal you haven't seen."),
              ("Lütfen iyi bakın. Bu mühür ara sıra ısınıyor, sanki canlıymış gibi.", "Please look closely. It grows warm now and then, as if it were alive.")),
}
for key, k in KAGES.items():
    scene("kage_" + key, [
        L("narrator", *k["arrive"]),
        L("you", *GREET[key][0], key="you_greet"),
        L("hana", *GREET[key][1], key=None if key == "leaf" else "2b"),
        L("kage_" + key, *k["seal"]),
        L("you", "Anılarımı biri mi kilitledi... yoksa ben mi?", "Did someone lock my memories away... or did I?", key="you_1"),
        L("kage_" + key, *DOUBT[key], key="4b"),
        L("kage_" + key, "Bir şey daha: bu köyde mi kalacaksın, yoksa yoluna mı devam edeceksin?",
          "One more thing: will you stay in this village, or go on your way?"),
    ], choices=[
        C("join", "Bu köye katılmak istiyorum.", "I want to join this village.", next="kage_end_" + key, do=["join_village"], cond="no_village"),
        C("wander", "Yoluma devam edeceğim.", "I'll go on my way.", next="kage_end_" + key, do=["flag:wanderer"], cond="no_village"),
        C("member", "Ben zaten bir köye bağlıyım. Sadece cevap arıyorum.", "I already belong to a village. I'm only looking for answers.",
          next="kage_end_" + key, cond="has_village"),
    ], music="explore")
    # the Kage knows the seal, not the light: the Whisper finds it, and that is how the place gets on the map
    scene("kage_end_" + key, [
        L("whisper", *k["light"]),
        L("narrator", "(Fısıltı'nın seni çektiği yer haritanda işaretlendi. Yaklaştıkça kolundaki mühür ısınır.)",
          "(The place the Whisper pulls you toward is marked on your map. The seal on your arm warms as you get closer.)"),
    ], music="explore", after=["gone:guide_" + dict(leaf="kakashi", sand="temari", mist="ao", cloud="darui", stone="kurotsuchi")[key], "met_kage"])

# ------------------------------------------------------------------ the way in to the Hokage: Hinata, then Kakashi
scene("leaf_hinata", [
    L("narrator", "Konoha'nın kapısından girer girmez açık renk gözlü bir kız önüne çıkıyor. Bakışları kolundaki mühre takılıyor.",
      "The moment you step through Konoha's gate a girl with pale eyes stops in front of you. Her gaze catches on the seal on your arm."),
    L("rec_hinata", "Ş-şey... Affedersiniz. Buralı değilsiniz, değil mi? Kolunuzdaki o işaret... parlıyor.",
      "U-um... Excuse me. You're not from here, are you? That mark on your arm... it's glowing."),
    L("you", "Merhaba. Evet, yolcuyuz. Bu mühür hakkında bir şey bilen birini arıyoruz.",
      "Hello. Yes, we're travellers. We're looking for someone who knows something about this seal.", key="you_1"),
    L("hana", "Mümkünse Hokage'yle görüşmek istiyoruz. Ben Hana, gezgin bir şifacıyım.",
      "We'd like to see the Hokage, if we may. I'm Hana, a wandering healer."),
    L("rec_hinata", "Ben Hinata. Hinata Hyūga. Hokage-sama yabancılarla hemen görüşmez... Ama Kakashi-sensei ne yapılacağını bilir. Beni takip edin, lütfen.",
      "I'm Hinata. Hinata Hyūga. Lady Hokage doesn't meet strangers right away... But Kakashi-sensei will know what to do. Please, follow me."),
], choices=[
    C("flirt", "Böyle bir rehberle kaybolmak bile güzel olurdu.", "With a guide like you, even getting lost would be nice.",
      next="leaf_hinata_blush", do=["rom:meet|hinata|play"]),
    C("go", "Teşekkürler, Hinata. Önden buyur.", "Thank you, Hinata. After you.",
      do=["rom:meet|hinata|warm", "npc:guide_kakashi|KAKASHI|leaf_kakashi|who.rec_kakashi|still|",
          "goal:lead|guide_hinata|leaf_kakashi|5|leaf_kakashi", "objective:follow_hinata"]),
], music="explore", do=["flag:leaf_guided", "npc:guide_hinata|HINATA|here|who.rec_hinata|still|"])
scene("leaf_hinata_blush", [
    L("rec_hinata", "E-ee?! Ben... şey... Kakashi-sensei'yi bekletmeyelim!", "W-what?! I... um... let's not keep Kakashi-sensei waiting!"),
    L("narrator", "Hinata kıpkırmızı olup önden yürümeye başlıyor. Hana sana yan yan bakıyor.",
      "Hinata turns bright red and starts walking ahead. Hana gives you a sideways look."),
    L("hana", "Köye gireli beş dakika olmadı.", "We haven't been in the village five minutes."),
], music="explore", after=["npc:guide_kakashi|KAKASHI|leaf_kakashi|who.rec_kakashi|still|",
                           "goal:lead|guide_hinata|leaf_kakashi|5|leaf_kakashi", "objective:follow_hinata"])
scene("leaf_kakashi", [
    L("rec_hinata", "Kakashi-sensei! Bu yolcular Hokage-sama ile görüşmek istiyor. Kolundaki mühre bir bakın...",
      "Kakashi-sensei! These travellers want to see Lady Hokage. Take a look at the seal on their arm..."),
    L("rec_kakashi", "Yo. ...Hm. Bu mührü ben de tanımıyorum. Bu da Hokage-sama'nın görmesi gereken bir şey demek.",
      "Yo. ...Hm. I don't know this seal either. Which means it's something Lady Hokage should see."),
    L("you", "Teşekkür ederim, efendim. Sizi de rahatsız ettik.", "Thank you, sir. We've troubled you too.", key="you_1"),
    L("rec_kakashi", "Rahatsızlık değil, iş. Benimle gelin. Hinata, teşekkürler; sen gidebilirsin.",
      "It's no trouble, it's work. Come with me. Hinata, thanks; you can go."),
], choices=[
    C("flirt", "Yolu gösterdiğin için sağ ol, Hinata. Umarım yine karşılaşırız.", "Thanks for showing us the way, Hinata. I hope we meet again.",
      next="leaf_hinata_bye"),
    C("go", "(Kakashi'yi takip et)", "(Follow Kakashi)", do=["gone:guide_hinata", "goal:lead|guide_kakashi|leaf_office|6|kage_leaf", "objective:follow_kakashi"]),
], music="explore")
scene("leaf_hinata_bye", [
    L("rec_hinata", "B-ben de... Yani, evet! Görüşürüz!", "M-me too... I mean, yes! See you!"),
    L("narrator", "Hinata başını eğip hızlı adımlarla uzaklaşıyor. Kakashi kitabının üstünden sana bakıp bir şey demiyor.",
      "Hinata bows her head and hurries away. Kakashi glances at you over his book and says nothing."),
], music="explore", after=["gone:guide_hinata", "goal:lead|guide_kakashi|leaf_office|6|kage_leaf", "objective:follow_kakashi"])

# ------------------------------------------------------------------ the way in to the other four Kage: a lower ninja, then a higher one
GUIDES = {
    "sand": dict(one=("KANKURO", "kankuro"), two=("TEMARI", "temari"), kage=("Kazekage", "Kazekage"),
        gate=("Kum Köyü'nün kapısında, sırtında sarılı bir kukla taşıyan bir ninja yolunu kesiyor. Gözü kolundaki mühre takılıyor.",
              "At the Sand's gate a shinobi with a wrapped puppet on his back blocks your way. His eye catches on the seal on your arm."),
        one_hi=("Dur bakalım. Kum'a izinsiz kimse girmez. Kolundaki o işaret de ne öyle?",
                "Hold it. Nobody walks into the Sand uninvited. And what's that mark on your arm?"),
        one_go=("Kankurō. Kazekage'nin abisiyim. Seni doğrudan ona götürmem; önce Temari bir baksın. Takip et.",
                "Kankurō. The Kazekage's older brother. I won't take you straight to him; Temari looks at you first. Follow me."),
        two_hi=("Temari, bu yolcular Kazekage'yi görmek istiyor. Kollarındaki mühre bak.",
                "Temari, these travellers want to see the Kazekage. Look at the seal on their arm."),
        two_go=("Hm. Ben de görmedim böylesini. Peki, Gaara'ya ben götürürüm. Kankurō, sen kapıya dön. Siz de geride kalmayın.",
                "Hm. I've never seen one like it either. Fine, I'll take you to Gaara. Kankurō, back to the gate. You two, keep up."),
        flirt=("Kum'un rüzgârı sert ama rehberi daha da sert görünüyor.", "The Sand's wind is harsh, but its guide looks even harsher."),
        flirt_back=("Görünmüyor, öyle. Yürü, ağzından bir şey daha kaçmadan.", "I don't look it, I am. Walk, before anything else slips out of your mouth.")),
    "mist": dict(one=("CHOJURO", "chojuro"), two=("AO", "ao"), kage=("Mizukage", "Mizukage"),
        gate=("Sisin içinden sırtında büyük, sarılı bir kılıç taşıyan gözlüklü bir genç çıkıyor. Kolundaki mühre bakıp gözlüğünü düzeltiyor.",
              "Out of the mist comes a young man with glasses and a large wrapped sword on his back. He looks at the seal on your arm and straightens his glasses."),
        one_hi=("Ş-şey... Burası Sis Köyü. Yabancıların girmesi yasak... Kolunuzdaki o işaret ne?",
                "U-um... This is the Mist Village. Strangers aren't allowed in... What is that mark on your arm?"),
        one_go=("Ben Chōjūrō. Mizukage-sama'nın korumasıyım. Ama böyle bir şeye önce Ao-san bakmalı. Benimle gelin, lütfen.",
                "I'm Chōjūrō. Lady Mizukage's guard. But Ao-san should look at something like this first. Please, come with me."),
        two_hi=("Ao-san, bu yolcular Mizukage-sama'yı görmek istiyor. Kollarındaki mühür...",
                "Ao-san, these travellers want to see Lady Mizukage. The seal on their arm..."),
        two_go=("Göz bandımın altındaki göz bile bu mührün içini göremiyor. Bu kötüye işaret. Mizukage-sama'ya ben götürürüm. Yanımdan ayrılmayın.",
                "Even the eye under my patch can't see inside this seal. That's a bad sign. I'll take you to Lady Mizukage. Stay beside me."),
        flirt=None, flirt_back=None),
    "cloud": dict(one=("KARUI", "karui"), two=("DARUI", "darui"), kage=("Raikage", "Raikage"),
        gate=("Bulut Köyü'nün kayalık merdivenlerinde kızıl saçlı bir kunoichi önünü kesiyor. Kolundaki mühre bakıp kaşlarını çatıyor.",
              "On the Cloud's rocky stairs a red-haired kunoichi bars your way. She looks at the seal on your arm and frowns."),
        one_hi=("Hey! Nereye gittiğini sanıyorsun? Kolundaki o şey ne, bir lanet mi?",
                "Hey! Where do you think you're going? What's that thing on your arm, a curse?"),
        one_go=("Karui. Raikage-sama'nın yanına öyle elini kolunu sallayarak çıkılmaz. Önce Darui. Takip et ve aptalca bir şey yapma.",
                "Karui. Nobody just strolls up to Lord Raikage. Darui first. Follow me and don't do anything stupid."),
        two_hi=("Darui! Bu ikisi Raikage-sama'yı görmek istiyor. Kolundaki işarete bak.",
                "Darui! These two want to see Lord Raikage. Look at the mark on their arm."),
        two_go=("Ah, zahmetli. ...Ama bu mühür benim çözebileceğim bir şey değil. Patrona götürelim. Karui, sağ ol.",
                "Ah, what a pain. ...But this seal isn't something I can untangle. Let's take it to the boss. Thanks, Karui."),
        flirt=("Lanet mi bilmem, ama seni görünce kalbim hızlandı.", "I don't know about a curse, but my heart sped up when I saw you."),
        flirt_back=("Ne?! Bir daha söyle de yumruğumu da gör! ...Yürü!", "What?! Say that again and you'll see my fist too! ...Walk!")),
    "stone": dict(one=("AKATSUCHI", "akatsuchi"), two=("KUROTSUCHI", "kurotsuchi"), kage=("Tsuchikage", "Tsuchikage"),
        gate=("Taş Köyü'nün girişinde, yıkık bir köprünün yanında iri yarı, güler yüzlü bir ninja önüne çıkıyor. Kolundaki mühre bakıp başını kaşıyor.",
              "At the Stone's entrance, beside a broken bridge, a big, smiling shinobi steps in front of you. He looks at the seal on your arm and scratches his head."),
        one_hi=("Hoop, dur bakalım dostum! Buradan geçmek için izin lazım. Kolundaki şu taş gibi işaret ne?",
                "Whoa, hold on there, friend! You need leave to pass here. What's that stony mark on your arm?"),
        one_go=("Ben Akatsuchi! Tsuchikage-sama'ya böyle bir şeyi Kurotsuchi götürür. Gelin, sizi ona bırakayım.",
                "I'm Akatsuchi! Something like this goes to Lord Tsuchikage through Kurotsuchi. Come, I'll take you to her."),
        two_hi=("Kurotsuchi! Bu yolcular dedeni, şey, Tsuchikage-sama'yı görmek istiyor. Kolundaki mühre bir bak.",
                "Kurotsuchi! These travellers want to see your grandpa, I mean, Lord Tsuchikage. Look at the seal on their arm."),
        two_go=("Hm. Bunu dedem görmeli. Ama bil ki gözüm üstünde. Akatsuchi, kapıya dön. Siz benimle gelin.",
                "Hm. Grandpa should see this. But know that my eye is on you. Akatsuchi, back to the gate. You two, with me."),
        flirt=("Gözünün üstümde olması hiç fena değil aslında.", "Your eye being on me isn't bad at all, actually."),
        flirt_back=("Hah! Cesursun, onu kabul ediyorum. Ama dedemin yanında bu cesareti sakın gösterme.",
                    "Hah! You're bold, I'll give you that. But don't you dare show that boldness in front of Grandpa.")),
}
ASK = {
    "sand": ("Selamlar. Kötü bir niyetimiz yok. Bu mühür hakkında bir şey bilen birini arıyoruz.", "Greetings. We mean no harm. We're looking for someone who knows something about this seal."),
    "mist": ("Seni telaşlandırmak istemedik. Bu işaretin ne olduğunu biz de öğrenmeye çalışıyoruz.", "We didn't mean to alarm you. We're trying to find out what this mark is ourselves."),
    "cloud": ("Lanet mi, bilmiyorum. Bilen birini bulmaya geldim.", "A curse? I don't know. I came to find someone who does."),
    "stone": ("İznimiz yok. Ama bir sorumuz var, sorup gideceğiz.", "We have no leave. We do have a question; we'll ask it and go."),
}
THANKS = {
    "sand": ("Teşekkür ederiz. Sorun çıkarmayız.", "Thank you. We won't be any trouble."),
    "mist": ("Peki. Hemen arkanızdayız.", "All right. We're right behind you."),
    "cloud": ("Bizi dinlediğin için sağ ol.", "Thanks for hearing us out."),
    "stone": ("Anlaşıldı. Saklayacak bir şeyim yok. Bildiğim kadarıyla.", "Understood. I have nothing to hide. As far as I know."),
}
FLIRT_HANA = {
    "sand": ("Her köyde bir tane mi bulacaksın?", "Are you going to find one in every village?"),
    "cloud": ("Yumruğu gerçekten görecektin, biliyorsun değil mi?", "You know you really were about to see that fist, don't you?"),
    "stone": ("Bir gün o dilin yüzünden bir köyden kovulacağız.", "One day that tongue of yours will get us thrown out of a village."),
}
for v, g in GUIDES.items():
    v1, n1 = g["one"]; v2, n2 = g["two"]
    lead2 = ["gone:guide_" + n1, "goal:lead|guide_%s|%s_office|6|kage_%s" % (n2, v, v), "objective:follow_" + n2]
    lead1 = ["npc:guide_%s|%s|%s_guide2|who.rec_%s|still|" % (n2, v2, v, n2),
             "goal:lead|guide_%s|%s_guide2|5|%s_guide2" % (n1, v, v), "objective:follow_" + n1]
    scene(v + "_guide", [
        L("narrator", *g["gate"]),
        L("rec_" + n1, *g["one_hi"]),
        L("you", *ASK[v], key="you_1"),
        L("hana", "Mümkünse %s ile görüşmek istiyoruz. Ben Hana, gezgin bir şifacıyım." % g["kage"][0],
          "We'd like to see the %s, if we may. I'm Hana, a wandering healer." % g["kage"][1]),
        L("rec_" + n1, *g["one_go"]),
    ], choices=[C("go", "Teşekkürler. Önden buyur.", "Thank you. After you.", do=lead1)],
       music="explore", do=["flag:%s_guided" % v, "npc:guide_%s|%s|here|who.rec_%s|still|" % (n1, v1, n1)])
    two = [C("go", "(Takip et)", "(Follow)", do=lead2)]
    if g["flirt"]:
        two.insert(0, C("flirt", *g["flirt"], next=v + "_guide_flirt"))
        scene(v + "_guide_flirt", [
            L("rec_" + (n1 if v == "cloud" else n2), *g["flirt_back"]),   # at the Cloud it is Karui he flirts with
            L("hana", *FLIRT_HANA[v], key=None if v == "sand" else "2b"),
        ], music="explore", after=lead2)
    scene(v + "_guide2", [
        L("rec_" + n1, *g["two_hi"]),
        L("rec_" + n2, *g["two_go"]),
        L("you", *THANKS[v], key="you_1"),
    ], choices=two, music="explore")

scene("ch1_dream", [
    L("narrator", "O gece köyün kenarında, Hana'nın yaktığı ateşin başında uyuyakalıyorsun.",
      "That night you fall asleep by the fire Hana built at the edge of the village."),
    L("narrator", "Rüyanda bir köy yanıyor. Bir çocuk ağlıyor. Biri, senin sesinle, \"Sözünü tut\" diyor.",
      "In your dream a village burns. A child is crying. Someone says, in your voice: \"Keep your word.\""),
    L("narrator", "Suya eğiliyorsun. Sudaki yüz bir an başka birinin yüzü oluyor, sonra yine bu yabancı yüz.",
      "You bend over water. For a moment the face in it is someone else's, then this stranger's face again."),
    L("whisper", "Hatırlamaya başladın. Bunu sevmeyeceksin.", "You've started to remember. You won't like it."),
], mode="memory", music="memory", next="ch1_end")

scene("ch1_end", [
    L("hana", "Uyan! Sayıklıyordun. Şu parşömen... cebinden düştü. Üstünde kanla yazılmış bir mühür var.",
      "Wake up! You were talking in your sleep. This scroll... it fell out of your pocket. There's a seal on it, written in blood."),
    L("narrator", "(Shinobi Köken Parşömeni'ni okuyunca kanının sırrı, yani klanın ortaya çıkar.)",
      "(Read the Shinobi Origin Scroll and the secret of your blood, your clan, comes out.)"),
    L("hana", "Bir şey daha var. Dün pazarda tüccarlar konuşuyordu: Kum'da, Sis'te, Bulut'ta, Taş'ta da birkaç gecedir mavi ışıklar görülüyormuş.",
      "There's something else. Yesterday merchants at the market were talking: for a few nights blue lights have been seen by the Sand, the Mist, the Cloud and the Stone too."),
    L("you", "Birkaç gecedir mi? Ben de birkaç gece önce uyandım...", "A few nights? I woke a few nights ago too...", key="you_1"),
    L("hana", "Köylerin hepsi haritamda var. Hangisine gidersen git, ben de seninleyim.",
      "Every village is on my map. Whichever you go to, I'm with you."),
    L("whisper", "Tesadüf değil. O ışıkların her birinde senden bir parça yanıyor; ben hissediyorum. Köylere git, gerisini ben gösteririm.",
      "It's no coincidence. In every one of those lights a piece of you is burning; I can feel it. Go to the villages, I'll show you the rest."),
    L("narrator", "BÖLÜM 1 SONU.", "END OF CHAPTER 1."),
    L("narrator", "BÖLÜM 2: MAVİ IŞIKLAR. Haritadaki köylere yürü; Fısıltı seni ışıklara götürecek.",
      "CHAPTER 2: THE BLUE LIGHTS. Walk to the villages on your map; the Whisper will lead you to the lights."),
], music="", after=["give_origin", "stage:ch2", "objective:fragment"])

# ------------------------------------------------------------------ chapter 2: the memory fragments
# Each piece is a memory scene (red edges): the player lives a moment from the war years and chooses how they
# remember it. The choice is light or shadow; the Whisper always knows a little more than it says.

FRAGMENTS = {
    "leaf": dict(
        lines=[("narrator", "Taşa dokunduğun anda dünya kararıyor. Yağmur. Ellerinde bir kunai, önünde bir mezar taşı.",
                "The moment you touch the stone the world goes dark. Rain. A kunai in your hands, a gravestone before you."),
               ("narrator", "Taşa bir isim kazıyorsun. Harfler senin elinden çıkıyor ama okuyamıyorsun; yağmur hepsini siliyor.",
                "You are carving a name into the stone. The letters come from your hand but you cannot read them; the rain washes them away."),
               ("you", "Özür dilerim. Bunu senin için yapıyorum.", "I'm sorry. I'm doing this for you."),
               ("narrator", "Arkandan bir ses: \"Bunu yapma. Bir kez kazırsan geri dönüşü yok.\"", "A voice behind you: \"Don't. Once you carve it there's no going back.\"")],
        light=("Kunaiyi bırak", "Drop the kunai"), shadow=("Kazımaya devam et", "Keep carving"),
        whisper=("O isim... Bir gün onu da hatırlayacaksın. Ve keşke hatırlamasaydım diyeceksin.",
                 "That name... One day you'll remember it too. And you'll wish you hadn't."),
        note=("Adını taşa kazıdım, yağmur sildi. Belki böylesi daha iyi; o adı taşıyacak kadar güçlü değilim.",
              "I carved your name into the stone and the rain washed it away. Maybe that's for the best; I'm not strong enough to carry that name.")),
    "sand": dict(
        lines=[("narrator", "Kum gözlerini dolduruyor. Açtığında gece; bir kukla atölyesi alevler içinde.",
                "Sand fills your eyes. When they open it is night; a puppet workshop is in flames."),
               ("narrator", "Masanın altında küçük bir çocuk saklanıyor. Gözleri sana bakıyor. Elinde yarım kalmış bir kukla.",
                "A small child hides under the table. Its eyes are on you. In its hands, a half-finished puppet."),
               ("you", "Kimse burada olmamalıydı. Boş olacaktı.", "No one was supposed to be here. It was meant to be empty."),
               ("narrator", "Tavan kirişi çatırdıyor. Bir nefeslik zamanın var.", "A roof beam creaks. You have one breath of time.")],
        light=("Çocuğu dışarı taşı", "Carry the child out"), shadow=("Arkanı dön ve git", "Turn and walk away"),
        whisper=("O çocuk Yuzuki'ydi. Seni hatırlamıyor. Ama rüyalarında hâlâ onu dumandan çıkaran bir çift kol var.",
                 "That child was Yuzuki. She doesn't remember you. But in her dreams there is still a pair of arms carrying her out of the smoke."),
        note=("Atölyenin boş olduğuna kendimi inandırdım. İşime gelen buydu.",
              "I made myself believe the workshop was empty. It suited me.")),
    "mist": dict(
        lines=[("narrator", "Sis seni yutuyor. Eski iskeledesin; karşında genç bir ninja, elinde mühürlü bir parşömen.",
                "The mist swallows you. You are on the old pier; before you a young shinobi, a sealed scroll in his hand."),
               ("narrator", "\"Bunu Kage'ye götürürsem savaş biter,\" diyor Ryūsei. \"Gel benimle. Birlikte götürelim.\"",
                "\"If I take this to the Kage the war ends,\" says Ryūsei. \"Come with me. We'll take it together.\""),
               ("you", "Parşömende ne yazıyor, Ryūsei?", "What does the scroll say, Ryūsei?"),
               ("narrator", "Gülümsüyor. \"Senin adın.\"", "He smiles. \"Your name.\"")],
        light=("Ona güven", "Trust him"), shadow=("Parşömeni ondan al", "Take the scroll from him"),
        whisper=("Ryūsei o gece iskeleden dönmedi. Parşömen de dönmedi. Ama sen döndün.",
                 "Ryūsei didn't come back from the pier that night. Neither did the scroll. But you did."),
        note=("R. haklıydı. Adım o parşömende yazılı kalsaydı her şey biterdi. Bitmesine izin veremezdim.",
              "R. was right. Had my name stayed on that scroll it would all have ended. I couldn't let it end.")),
    "cloud": dict(
        lines=[("narrator", "Rüzgâr kulaklarında uğulduyor. Taş bir koridor; elinde ağır bir anahtar.",
                "Wind howls in your ears. A stone corridor; a heavy key in your hand."),
               ("narrator", "Hücrenin içindeki yaşlı adam parmaklıklara yaslanmış, sana bakıyor. Gözleri sakin.",
                "The old man in the cell leans on the bars, watching you. His eyes are calm."),
               ("narrator", "\"Kilitle istersen,\" diyor. \"Sen dönünce ben burada olacağım. Hep olacağım.\"",
                "\"Lock it if you like,\" he says. \"When you come back I'll be here. I always will.\""),
               ("you", "Neden kaçmıyorsun? Kapı açık.", "Why don't you run? The door is open.")],
        light=("Anahtarı bırak", "Leave the key"), shadow=("Kapıyı kilitle", "Lock the door"),
        whisper=("O adam yıllardır duvara bir yüz çiziyor. Sorgu odasının kapısındaki katibin yüzünü. Bir türlü benzetemiyor.",
                 "For years that man has drawn a face on his wall. The face of the clerk at the interrogation room door. He can never get it right."),
        note=("Yaşlı adam her şeyi biliyor. Onu susturmanın tek yolu onu beklemeye bırakmaktı.",
              "The old man knows everything. The only way to silence him was to leave him waiting.")),
    "stone": dict(
        lines=[("narrator", "Ayaklarının altında toprak titriyor. Bir köprünün ortasındasın; köprünün ayaklarına patlayıcı mühürler sarılmış.",
                "The ground trembles under your feet. You are in the middle of a bridge; explosive tags wrapped round its piers."),
               ("narrator", "Uzakta, köprünün başında genç bir usta bağırıyor: \"Daha bitmedi! Üstünde insanlar var!\"",
                "Far off, at the head of the bridge, a young builder shouts: \"It's not finished! There are people on it!\""),
               ("you", "Eğer bu köprü durursa, ordular geçer.", "If this bridge stands, the armies cross."),
               ("narrator", "Parmaklarının ucunda bir el mührü bekliyor.", "A hand seal waits at your fingertips.")],
        light=("Köprüden in", "Step off the bridge"), shadow=("Mühürleri ateşle", "Fire the tags"),
        whisper=("Genta o gün köprünün başındaydı. Hâlâ her sabah oraya gidiyor. Kimi beklediğini biliyor musun?",
                 "Genta was at the head of the bridge that day. He still goes there every morning. Do you know who he waits for?"),
        note=("Köprü yıkıldı ve savaş bir gün daha uzadı. Sonra bir ay. Sonra bir yıl. Beş yıl olana kadar.",
              "The bridge fell and the war went on one more day. Then a month. Then a year. Until it was five years.")),
}
# who stands in each memory (StoryPlaces y_mem_<key>_npc): plain looks, no famous faces
MEMORY_NPC = dict(leaf="LEAF_CHUNIN", sand="SAND_GENIN", mist="MIST_GENIN", cloud="SHINOBI_WORKER", stone="STONE_GENIN")
LIGHT = ("Mavi ışık artık seni itmiyor. Kolundaki mühür onunla aynı ritimde atıyor. Elini uzatıyorsun ve ışık seni içine çekiyor; bir anda başka bir yerde, başka bir zamandasın.",
         "The blue light no longer pushes you back. The seal on your arm beats in time with it. You reach out and the light pulls you in; all at once you are somewhere else, in another time.")
for key, f in FRAGMENTS.items():
    scene("frag_" + key, [L("narrator", *LIGHT)] + [L(who, t, e) for who, t, e in f["lines"]], choices=[
        C("light", *f["light"], next="frag_end_" + key, do=["light:1", "fragment"], remember=True),
        C("shadow", *f["shadow"], next="frag_end_" + key, do=["shadow:1", "fragment"], remember=True),
    ], do=["memory:" + key, "npc:mem|%s|y_mem_%s_npc|who.mem_%s|still|" % (MEMORY_NPC[key], key, key)], mode="memory", music="memory", timer=15, default="shadow")
    scene("frag_end_" + key, [
        L("whisper", *f["whisper"]),
        L("narrator", "Avucunda buruşmuş bir kâğıt var. Üstündeki el yazısı... senin el yazın.",
          "There is a crumpled paper in your palm. The handwriting on it... is yours."),
    ], music="memory", after=["gone:mem", "memory_back", "note:" + key, "check_crack"])
    NOTES_TR["note." + key], NOTES_EN["note." + key] = f["note"]

# ------------------------------------------------------------------ the armband's journal

OBJECTIVES = {
    "talk_hana": ("Mağaradaki yabancıyla konuş.", "Talk to the stranger in the cave."),
    "leave_cave": ("Mağaradan çık.", "Leave the cave."),
    "defeat_raijin": ("Saldırganı durdur.", "Stop the attacker."),
    "crossroads": ("Beş yolun ayrıldığı kavşağa git (%s blok, %s).", "Go to the crossroads of the five roads (%s blocks, %s)."),
    "travel": ("Seçtiğin köye git (%s blok, %s).", "Go to the village you chose (%s blocks, %s)."),
    "follow_hinata": ("Hinata'yı takip et (%s blok, %s).", "Follow Hinata (%s blocks, %s)."),
    "follow_kakashi": ("Kakashi'yi takip et, Hokage'ye gidiyorsunuz (%s blok, %s).", "Follow Kakashi to the Hokage (%s blocks, %s)."),
    "follow_kankuro": ("Kankurō'yu takip et (%s blok, %s).", "Follow Kankurō (%s blocks, %s)."),
    "follow_chojuro": ("Chōjūrō'yu takip et (%s blok, %s).", "Follow Chōjūrō (%s blocks, %s)."),
    "follow_karui": ("Karui'yi takip et (%s blok, %s).", "Follow Karui (%s blocks, %s)."),
    "follow_akatsuchi": ("Akatsuchi'yi takip et (%s blok, %s).", "Follow Akatsuchi (%s blocks, %s)."),
    "follow_temari": ("Temari'yi takip et, Kazekage'ye gidiyorsunuz (%s blok, %s).", "Follow Temari to the Kazekage (%s blocks, %s)."),
    "follow_ao": ("Ao'yu takip et, Mizukage'ye gidiyorsunuz (%s blok, %s).", "Follow Ao to the Mizukage (%s blocks, %s)."),
    "follow_darui": ("Darui'yi takip et, Raikage'ye gidiyorsunuz (%s blok, %s).", "Follow Darui to the Raikage (%s blocks, %s)."),
    "follow_kurotsuchi": ("Kurotsuchi'yi takip et, Tsuchikage'ye gidiyorsunuz (%s blok, %s).", "Follow Kurotsuchi to the Tsuchikage (%s blocks, %s)."),
    "fragment": ("Haritadaki işaretlere yürü: köyler ve Fısıltı'nın gösterdiği mavi ışıklar (%s/3 anı).",
                 "Walk to the marks on your map: the villages and the blue lights the Whisper shows you (%s/3 memories)."),
    "crack": ("Mühür kanıyor. Fısıltı'yı dinle.", "The seal is bleeding. Listen to the Whisper."),
    "next": ("En yakın işaret: %s blok, %s.", "Nearest mark: %s blocks, %s."),
    "none": ("Köyde dolaş, dinlen. Yol yakında seni çağıracak.", "Walk around the village and rest. The road will call you soon."),
    "elsewhere": ("Hikaye Shinobi Dünyası'nda sürüyor. Oraya dön (Shinobi Dünyası tuşu); görevin seni orada bekliyor.", "The story goes on in the Shinobi World. Go back there (the Shinobi World key); your task waits for you."),
}
EXTRA = {
    "who.narrator": ("", ""), "who.whisper": ("Fısıltı", "The Whisper"), "who.hana": ("Hana Kurogane", "Hana Kurogane"),
    "who.raijin": ("Sessiz Ninja", "The Silent Shinobi"), "who.rec_kakashi": ("Kakashi Hatake", "Kakashi Hatake"), "who.rec_kankuro": ("Kankurō", "Kankurō"), "who.rec_temari": ("Temari", "Temari"), "who.rec_chojuro": ("Chōjūrō", "Chōjūrō"), "who.rec_ao": ("Ao", "Ao"), "who.rec_karui": ("Karui", "Karui"), "who.rec_darui": ("Darui", "Darui"), "who.rec_akatsuchi": ("Akatsuchi", "Akatsuchi"), "who.rec_kurotsuchi": ("Kurotsuchi", "Kurotsuchi"), "who.you": ("Sen", "You"),
    "who.guard_leaf": ("Yaprak Muhafızı", "Leaf Guard"), "who.guard_sand": ("Kum Muhafızı", "Sand Guard"),
    "who.guard_mist": ("Sis Muhafızı", "Mist Guard"), "who.guard_cloud": ("Bulut Muhafızı", "Cloud Guard"),
    "who.guard_stone": ("Taş Muhafızı", "Stone Guard"),
    "who.mem_leaf": ("Arkandaki ses", "The voice behind you"), "who.mem_sand": ("Çocuk", "The child"),
    "who.mem_mist": ("Ryūsei", "Ryūsei"), "who.mem_cloud": ("Yaşlı adam", "The old man"), "who.mem_stone": ("Genç usta", "The young builder"),
    "who.kage_leaf": ("Hokage", "Hokage"), "who.kage_sand": ("Kazekage", "Kazekage"), "who.kage_mist": ("Mizukage", "Mizukage"),
    "who.kage_cloud": ("Raikage", "Raikage"), "who.kage_stone": ("Tsuchikage", "Tsuchikage"),
    "map.title": ("Hana'nın Haritası", "Hana's Map"),
    "map.you": ("Sen", "You"), "map.cave": ("Sessiz Mağara", "The Silent Cave"), "map.cross": ("Beş Yol Kavşağı", "Crossroads of Five Roads"),
    "map.village": ("Gideceğin köy", "The village you chose"), "map.kage": ("Mavi ışık söylentisi: köyün Kage'siyle konuş", "Rumour of a blue light: speak with the village's Kage"),
    "map.frag": ("Mavi ışık", "A blue light"), "map.done": ("Sönen ışık (anı bulundu)", "A light gone out (memory found)"),
    "map.hint": ("Fare tekerleği: yakınlaştır. Sürükle: kaydır.", "Mouse wheel: zoom. Drag: pan."),
    "map.tooltip": ("Hikayenin seni beklediği yerler işaretli. Sağ tıkla.", "The places the story waits for you are marked. Right-click."),
    "note.title": ("Buruşmuş Not", "Crumpled Note"), "note.author": ("?", "?"),
    "lost_name": ("Kayıp", "Lost"),
    "remember": ("Bu seçim hatırlanacak.", "This choice will be remembered."),
    "continue": ("Devam", "Continue"),
    "seal.0": ("Mühür: soğuk", "Seal: cold"), "seal.1": ("Mühür: ılık", "Seal: lukewarm"),
    "seal.2": ("Mühür: sıcak", "Seal: warm"), "seal.3": ("Mühür: yakıcı!", "Seal: burning!"),
    "dir.0": ("güney", "south"), "dir.1": ("güneybatı", "south-west"), "dir.2": ("batı", "west"), "dir.3": ("kuzeybatı", "north-west"),
    "dir.4": ("kuzey", "north"), "dir.5": ("kuzeydoğu", "north-east"), "dir.6": ("doğu", "east"), "dir.7": ("güneydoğu", "south-east"),
    "armband_received": ("Elinde bir Mühürlü Kol Bandı var. Sağ tıkla.", "You hold a Sealed Armband. Right-click it."),
    "free_chosen": ("Serbest oyun. Fikrin değişirse kol bandına yine sağ tıkla.", "Free play. If you change your mind, right-click the armband again."),
    "not_shinobi_world": ("Shinobi dünyası kapalı; hikaye başlatılamadı.", "The shinobi world is unavailable; the story could not start."),
    "spawns_paused": ("Hikaye başladı: düşman ninjalar şimdilik bu dünyada doğmuyor.", "The story began: hostile shinobi do not spawn in this world for now."),
    "tooltip": ("Kırmızı bir mühür. Sağ tıkla: hikaye.", "A red seal. Right-click: the story."),
    # the story panel (U), HIKAYE_BOLUM5_6_PLAN.md 6
    "panel.title": ("Unutulan Shinobi", "The Forgotten Shinobi"),
    "journal.where_main": ("Shinobi Dünyası", "The Shinobi World"),
    "journal.goals": ("Hedefler", "Objectives"),
    "journal.heart": ("Gönül: %s", "Affection: %s"),
    "journal.bond.story": ("%1$s ile yolun kesişti. Ne kadar yakınlaşacağınız sözlerine, hediyelerine ve yaptıklarına bağlı.",
                           "Your road crossed that of %1$s. How close you grow depends on your words, your gifts and your deeds."),
    "journal.bond.ask": ("%1$s ile konuş: senden isteyeceği bir şey var.", "Talk to %1$s: she has something to ask of you."),
    "journal.bond.know": ("%1$s ile sohbet et ya da ona hediye ver (günde bir). 8 çiçekli buket en güzelidir.",
                          "Chat with %1$s or give her a gift (one a day). The eight-flower bouquet is the finest."),
    "journal.bond.confess": ("Kalbini %1$s ile paylaşabilirsin (+30 puan geçildi).", "You may open your heart to %1$s (past +30)."),
    "journal.bond.propose": ("+90'ı geçtiniz: %1$s ile konuşup evlenme teklif edebilirsin.", "Past +90: talk to %1$s and you may propose."),
    "journal.bond.married": ("Evlisiniz. %1$s seninle yola çıkabilir ya da evde bekleyebilir.", "You are married. %1$s can travel with you or wait at home."),
    "journal.bond.cold": ("Aranız soğuk. %1$s ile konuşarak ve hediyelerle gönlünü almayı dene.", "Things are cold. Try to win %1$s back with talk and gifts."),
    "journal.parted.-1": ("%1$s yollarınızı ayırdı.", "%1$s parted ways with you."),
    "journal.parted.-2": ("%1$s artık yok.", "%1$s is gone."),
    "goal.busy": ("Önce açık işini bitir: tanık seni bekliyor, ama bir köyün işi hâlâ yarım.", "Finish your open task first: this witness can wait, another village's errand is still half done."),
    "pending_hint": ("Yarım kalan bir konuşma var; hikaye onu bekliyor. Görev günlüğünü (I) aç, \"Sahneye dön\".", "A talk was left unfinished; the story waits for it. Open the quest journal (I), then \"Back to scene\"."),
    "goal.away": ("Görevin yerinden uzaklaştın. Zaman, dönene kadar işlemiyor.", "You've left the task's place. Time stands still until you're back."),
    "truce": ("Önce sahneyi oku (kol bandı). Konuşma bitene kadar kimse vurmuyor.", "Read the scene first (armband). Nobody strikes until the talk is over."),
    "reward.chapter": ("Bölüm %s tamamlandı: +%s skill puanı, +%s jutsu puanı.", "Chapter %s complete: +%s skill points, +%s jutsu points."),
    "reward.memory": ("Hafızan yerine geldi; eski gücün de geri döndü: +%s Ninjutsu, +%s Medical, +%s Taijutsu.",
                      "Your memory is whole, and your old strength returns: +%s Ninjutsu, +%s Medical, +%s Taijutsu."),
    "panel.tab.main": ("Ana Hikaye", "Main Story"), "panel.tab.side": ("Yan Hikayeler", "Side Stories"),
    "panel.tab.red": ("Teşkilat", "The Organisation"), "panel.tab.white": ("Ak Yol", "The White Road"),
    "panel.chapters": ("Bölümler", "Chapters"), "panel.chapter": ("Bölüm %s: %s", "Chapter %s: %s"),
    "panel.ch.0": ("Uyanış", "Awakening"), "panel.ch.1": ("Beş Yol", "Five Roads"), "panel.ch.2": ("Mavi Işıklar", "Blue Lights"),
    "panel.ch.3": ("Gönderilemeyen Mektup", "The Unsent Letter"), "panel.ch.4": ("Çatlak", "The Crack"),
    "panel.ch.5": ("Kırılma", "Breaking"), "panel.ch.6": ("???", "???"),
    "panel.ch.6.red": ("Kızıl Yol", "The Red Road"), "panel.ch.6.white": ("Ak Yol", "The White Road"),
    "panel.now": ("Şimdi", "Now"),
    "panel.track_on": ("Takip: açık", "Follow: on"), "panel.track_off": ("Takip: kapalı", "Follow: off"),
    "panel.track_hint": ("Açıkken ana hikayenin hedefi ekranda ve dünyada işaretlenir.",
                         "While on, the main story's goal is marked on the screen and in the world."),
    "panel.map": ("Harita", "Map"),
    "panel.pending": ("Bekleyen sahneye dön", "Back to the waiting scene"),
    "panel.not_started": ("Hikaye başlamadı. Mühürlü Kol Bandı'na sağ tıkla.", "The story has not begun. Right-click the Sealed Armband."),
    "panel.side_none": ("Henüz yan hikaye yok. Yolda karşına çıkacaklar.", "No side stories yet. They will find you on the road."),
    "panel.path_soon": ("Bu sayfa seçtiğin yolla dolacak.", "This page will fill with the road you chose."),
    # the inner voice: one line atop the page, by chapter (the player's own thought, never the Whisper's)
    "panel.voice.0": ("Kimim ben? Bu mağara neden bu kadar tanıdık?", "Who am I? Why does this cave feel so familiar?"),
    "panel.voice.0_done": ("Ellerim savaşmayı biliyor. Ben bilmiyorum.", "My hands know how to fight. I do not."),
    "panel.voice.1": ("Beş yol. Hangisi beni bana götürür?", "Five roads. Which one leads me back to myself?"),
    "panel.voice.1_done": ("Yabancılar bana iyi davranıyor. Neden içim rahat değil?", "Strangers are kind to me. Why can I not rest?"),
    "panel.voice.2": ("Her ışık bir parça. Parçalar birleşince ne göreceğim?", "Every light is a piece. What will I see when they come together?"),
    "panel.voice.2_done": ("O el yazısı benim. Bunu hatırlamak istemiyorum.", "That handwriting is mine. I do not want to remember this."),
    "panel.voice.3": ("Bir kadın kocasını bekliyor. Neden bu kadar acıtıyor?", "A woman waits for her husband. Why does it hurt this much?"),
    "panel.voice.3_done": ("Mühür kanıyor. Bir şey dışarı çıkmak istiyor.", "The seal is bleeding. Something wants out."),
    "panel.voice.4": ("Aynada kim var? Görmeye hazır mıyım?", "Who is in the mirror? Am I ready to see?"),
    "panel.voice.4_done": ("Hepsini ben yaptım. Hepsini.", "I did all of it. All of it."),
    "panel.voice.5": ("Ses susmuyor.", "The voice will not stop."),
    "panel.voice.5_done": ("Hâlâ buradayım. Şimdi ne olacak?", "I am still here. What now?"),
    "panel.voice.6": ("Bu yolun sonunu ben seçtim.", "I chose where this road ends."),
    "panel.voice.6_done": ("Bitti.", "It is over."),
}


sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import story_chapters  # noqa: E402  chapters 2-4 (HIKAYE_TAM_METIN.md)
import story_ch5  # noqa: E402  chapter 5, the common opening (HIKAYE_BOLUM5_6_PLAN.md 3)
import story_recruits  # noqa: E402  chapter 5A, the Red Road's recruits (HIKAYE_BOLUM5_6_PLAN.md 4)
import story_ch6_red  # noqa: E402  chapter 6A, the Great War and the villages (HIKAYE_BOLUM5_6_PLAN.md 4)
import story_union  # noqa: E402  chapters 5B-6B, the White Road (HIKAYE_BOLUM5_6_PLAN.md 5)
import story_council  # noqa: E402  the Union's council requests, after the White Road
import story_romance  # noqa: E402  romance (StoryRomance.java)
import story_side  # noqa: E402  village errands and the pupil (StorySide.java)
import story_tales  # noqa: E402  side quests and the quiet scenes between chapters (StoryTale.java)
import story_lanterns  # noqa: E402  the interlude between 3 and 4, and what leads to it (HIKAYE_ARA_BOLUM.md)
import story_toru  # noqa: E402  the nameless grave, after the letter (StorySide.TORU)

story_chapters.add(scene, L, C, OBJECTIVES, EXTRA)
story_ch5.add(scene, L, C, OBJECTIVES, EXTRA)
story_recruits.add(scene, L, C, OBJECTIVES, EXTRA)
story_ch6_red.add(scene, L, C, OBJECTIVES, EXTRA)
story_union.add(scene, L, C, OBJECTIVES, EXTRA)
story_council.add(scene, L, C, OBJECTIVES, EXTRA)
story_romance.add(scene, L, C, OBJECTIVES, EXTRA)
story_side.add(scene, L, C, OBJECTIVES, EXTRA)
story_toru.add(scene, L, C, OBJECTIVES, EXTRA)
story_tales.add(scene, L, C, OBJECTIVES, EXTRA)
story_lanterns.add(scene, L, C, OBJECTIVES, EXTRA)


def main(root):
    T = "text.naruto_shinobi_nations.story."
    tr, en, out = {}, {}, {}
    for sid, sc in S.items():
        lines = []
        n = 0
        for line in sc["lines"]:
            if not (line.get("key") or "").startswith("you_"):   # the player's own words ("you_…") don't renumber the lines after them
                n += 1
            key = f"{sid}.{line.get('key') or n}"
            tr[T + key], en[T + key] = line["tr"].replace("%name%", "%1$s"), line["en"].replace("%name%", "%1$s")
            lines.append(dict(who=line["who"], key="story." + key, cut=line["cut"]))
        choices = []
        for c in sc["choices"]:
            key = f"{sid}.c.{c['id']}"
            tr[T + key], en[T + key] = c["tr"].replace("%name%", "%1$s"), c["en"].replace("%name%", "%1$s")
            choices.append(dict(id=c["id"], key="story." + key, next=c["next"], do=c["do"], remember=c["remember"], cond=c["cond"]))
        out[sid] = dict(lines=lines, choices=choices, next=sc["next"], do=sc["do"], after=sc["after"], mode=sc["mode"],
                        music=sc["music"], timer=sc["timer"], default=sc["default"])
    for key, (t, e) in OBJECTIVES.items():
        tr[T + "objective." + key], en[T + "objective." + key] = t, e
    for key, (t, e) in EXTRA.items():
        tr[T + key], en[T + key] = t, e
    tr["item.naruto_shinobi_nations_story.sealed_armband"], en["item.naruto_shinobi_nations_story.sealed_armband"] = "Mühürlü Kol Bandı", "Sealed Armband"
    tr["item.naruto_shinobi_nations_story.story_map"], en["item.naruto_shinobi_nations_story.story_map"] = "Hana'nın Haritası", "Hana's Map"
    tr["item.naruto_shinobi_nations_story.flower_bouquet"], en["item.naruto_shinobi_nations_story.flower_bouquet"] = "Çiçek Buketi", "Flower Bouquet"
    tr["key.naruto_shinobi_nations_story.panel"], en["key.naruto_shinobi_nations_story.panel"] = "Hikaye paneli", "Story panel"
    tr["key.naruto_shinobi_nations_story.way"], en["key.naruto_shinobi_nations_story.way"] = "Görev işareti", "Quest marker"
    tr[T + "way.on"], en[T + "way.on"] = "Görev işareti açık", "Quest marker on"
    tr[T + "way.off"], en[T + "way.off"] = "Görev işareti kapalı", "Quest marker off"
    tr["key.naruto_shinobi_nations_story.journal"], en["key.naruto_shinobi_nations_story.journal"] = "Görev günlüğü", "Quest journal"
    tr["key.categories.naruto_shinobi_nations_story"], en["key.categories.naruto_shinobi_nations_story"] = "Unutulan Shinobi", "The Forgotten Shinobi"
    for key in NOTES_TR:
        tr[T + key], en[T + key] = NOTES_TR[key], NOTES_EN[key]
    for name in out:   # every next scene exists, and every scene an action plays or a goal leads to
        for nxt in [out[name]["next"]] + [c["next"] for c in out[name]["choices"]]:
            assert not nxt or nxt in out, (name, nxt)
        choices = out[name]["choices"]   # nobody may stand before a question with no answer open to them
        conds = {c.get("cond", "") for c in choices}
        assert not choices or "" in conds or {"no_village", "has_village"} <= conds, (name, conds)
        assert not out[name].get("timer") or any(c["id"] == out[name]["default"] and not c.get("cond") for c in choices), (name, "timer")
        actions = out[name]["do"] + out[name]["after"] + [a for c in out[name]["choices"] for a in c["do"]]
        for act in actions:
            if act.startswith("if:"):
                act = act.partition(">")[2]
            kind, _, arg = act.partition(":")
            parts = arg.split("|")
            refs = {"play": parts[:1], "branch": parts[1:3]}.get(kind, [])
            if kind == "goal":
                where = {"reach": [3], "night": [1], "nextnight": [1], "day": [1], "clear": [2], "collect": [2], "escort": [4], "lead": [4], "sneak": [4, 5],
                         "touch": [2], "touchall": [3], "wait": [2], "meet": []}[parts[0]]
                refs = [parts[i] for i in where]
            if kind == "wave" and len(parts) > 4 and parts[4].startswith("floor:"):
                refs = [parts[4][6:]]
            if kind == "wave" and len(parts) > 6:
                refs = [parts[6]]
            for ref in refs:
                assert ref in out, (name, act, ref)
    path = os.path.join(root, "story-addon/src/main/resources/data/naruto_shinobi_nations_story/story/scenes.json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
    lang = os.path.join(root, "story-addon/src/main/resources/assets/naruto_shinobi_nations_story/lang/")
    for name, table in (("tr_tr.json", tr), ("en_us.json", en)):
        p = lang + name
        raw = open(p, "rb").read()
        bom = raw.startswith(b"\xef\xbb\xbf")
        data = json.loads(raw.decode("utf-8-sig"))
        data = {k: v for k, v in data.items() if not k.startswith(T) and k not in ("item.naruto_shinobi_nations_story.sealed_armband", "item.naruto_shinobi_nations_story.story_map", "item.naruto_shinobi_nations_story.flower_bouquet")}
        data.update(table)
        text = json.dumps(data, ensure_ascii=False, indent=2) + "\n"
        open(p, "wb").write((b"\xef\xbb\xbf" if bom else b"") + text.encode("utf-8"))
    print("story:", len(out), "scenes,", len(tr), "lang keys")


if __name__ == "__main__":
    main(sys.argv[1])
