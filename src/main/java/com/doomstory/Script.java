package com.doomstory;

/** Every spoken line: {speaker, text}. Scene s, line n uses the sound slot voice/s<s>_line<n>.ogg */
public class Script {
    public static final String[][][] SCENES = {
            { // 1: Hook
                    {"Aap", "Doston, 47 din! Poore 47 din laga kar ye ghar banaya hai. Ab is duniya mein koi takat ise hila nahi sakti."},
                    {"Aap", "...Main ne “koi takat” bola tha, challenge nahi diya tha!"},
                    {"Doom", "DOOM aa chuka hai!"},
                    {"Aap", "Bhai DOOM bahar se bhi aa sakta tha, chhat se aana zaroori tha?"}
            },
            { // 2: Pehli mulaqat
                    {"Doom", "Aaj se ye duniya DOOM ki hai. Is ka naam hoga Doom-istan."},
                    {"Aap", "Theek hai, lekin registry dikhao. Plot mere naam hai."},
                    {"Doom", "DOOM ko kaghaz ki zaroorat nahi."},
                    {"Aap", "Ye baat patwari ko bol kar dikhao."},
                    {"Aap", "Meri sword! Is par Sharpness 5 thi!"},
                    {"Doom", "Ab is par Vitamin A hai."}
            },
            { // 3: Doom ki naukri
                    {"Doom", "Mera 100 block ooncha statue banao."},
                    {"Aap", "Mazdoori kitni milegi?"},
                    {"Doom", "Tumhari zindagi."},
                    {"Aap", "Overtime ke saath?"},
                    {"Doom", "Ye kya hai?!"},
                    {"Aap", "Modern art, sir. Aap nahi samjhenge."},
                    {"Doom", "...Ye bhi DOOM ke plan ka hissa tha."}
            },
            { // 4: Jugaad plan
                    {"Aap (dheere se)", "Doston, is se larr kar nahi jeet sakte. Dimaag lagana parega. Aur mere paas dimaag... thora sa hai."},
                    {"Aap", "Return policy itni tez?"},
                    {"Doom", "DOOM kisi se nahi darta... ye anday kis ne diye mere takht par?!"},
                    {"Aap", "Sir, birthday mubarak."},
                    {"Doom", "(khamoshi) ...Pehli baar kisi ne DOOM ko cake diya hai."},
                    {"Doom", "DHOKA!"}
            },
            { // 5: Final fight
                    {"Doom", "Ab DOOM rehem nahi karega!"},
                    {"Aap", "Pehle kab kiya tha?"},
                    {"Villager", "Hmmm!"},
                    {"Aap", "Tarjuma: “Is ne hamare emerald bhi le liye thay.”"},
                    {"Doom", "DOOM wapas aayegaaaaa!"}
            },
            { // 6: Ending
                    {"Aap", "To doston, duniya bach gayi. Ghar nahi bacha, lekin duniya bach gayi."},
                    {"Aap", "Agar Part 2 chahiye to like karo, subscribe karo, aur comment mein batao agla villain kaun ho. Milte hain agli video mein!"}
            }
    };

    public static final String NOTE = "“Chhat ka bill bhejo. Cake acha tha.” – Doom";
}
