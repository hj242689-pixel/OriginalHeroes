# Original Heroes (Minecraft 1.20.1, Forge 47)

## बिल्ड कैसे करें
1. JDK 17 इंस्टॉल करो।
2. files.minecraftforge.net से Forge 1.20.1 का **MDK** डाउनलोड करके खोलो।
3. MDK का `src` फ़ोल्डर हटा दो। इस प्रोजेक्ट का `src`, `build.gradle`, `settings.gradle`, `gradle.properties` MDK में कॉपी करो।
4. उस फ़ोल्डर में टर्मिनल खोलो: Windows पर `gradlew build`, Linux/Mac पर `./gradlew build`.
5. `build/libs/originalheroes-1.0.0.jar` को `.minecraft/mods` में डालो (Forge 1.20.1 इंस्टॉल होना चाहिए)।

टेस्ट के लिए: `gradlew runClient`

## कंट्रोल
| Key | काम |
|---|---|
| R | एबिलिटी 1 (लेवल 1) |
| V | एबिलिटी 2 (लेवल 2) |
| G | एबिलिटी 3 (लेवल 3) |
| H | क्वेस्ट देखो / हीरो चुनो |

## हीरो
| हीरो | पावर (हमेशा) | R | V | G |
|---|---|---|---|---|
| सूर्य | उड़ान (Space दो बार; क्रिएटिव जैसी), ताकत | सन डैश | ग्राउंड स्लैम | सन बीम |
| प्रहरी | ग्लाइड (हवा में Shift दबाए रखो) | डिस्क थ्रो | स्मोक स्क्रीन | लालटेन साइट |
| बेल | दीवार चढ़ना, ऊँची कूद | ग्रैपल | स्नेयर | व्हर्ल |
| वज्र | हीलिंग, खाली हाथ से ज़्यादा डैमेज | लंज | क्लॉ स्पिन | फ्यूरी |

## क्वेस्ट लाइन
- लेवल 1 से 2: 10 दुश्मन मॉब मारो + 10 बार एबिलिटी, फिर Level 2 Core पर right-click.
- लेवल 2 से 3: 25 मॉब + 25 बार एबिलिटी, फिर Level 3 Core.
- क्रिएटिव मोड में कोर बिना क्वेस्ट के चल जाता है (टेस्टिंग के लिए)।

## रेसिपी (3x3 क्राफ्टिंग टेबल)
X = हीरो का मटेरियल: सूर्य = Glowstone Dust, प्रहरी = Ink Sac, बेल = Vine, वज्र = Flint

    निशान (Emblem)      Core Level 2        Core Level 3
    Iron  X  Iron       Gold  X  Gold       Dia   X   Dia
     X   Dia  X          X   Dia  X          X  Blaze  X
    Iron  X  Iron       Gold  X  Gold       Dia   X   Dia
                                                 (Blaze = Blaze Rod)

पहली बार हीरो स्क्रीन से मुफ़्त चुनते हो। बाद में बदलने के लिए उस हीरो का निशान बनाकर right-click करो।
सारे आइटम क्रिएटिव के "Original Heroes" टैब में भी हैं।
