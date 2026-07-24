import java.util.*;

public class GameDatabase {
    public static Map<String, List<Fish>> mapDatabase = new HashMap<>();

    public static void initDatabase() {
        mapDatabase.clear();

        // Sungai / danau (key: "danau")
        List<Fish> sungaiList = new ArrayList<>();
        // Existing river fish
        sungaiList.add(new Fish("Ikan Mas",              700,   15, "Common",    "Sungai/fish_mas.png",            "shallow"));
        sungaiList.add(new Fish("Ikan Mujair",           400,   10, "Common",    "Sungai/fish_mujair.png",         "shallow"));
        sungaiList.add(new Fish("Ikan Sapu-sapu",        250,    8, "Common",    "Sungai/fish_sapu-sapu.png",      "shallow"));
        sungaiList.add(new Fish("Ikan Gurame",          1800,   20, "Rare",      "Sungai/fish_gurame.png",         "mid"));
        sungaiList.add(new Fish("Ikan Arwana",          5000,   35, "Rare",      "Sungai/fish_arwana.png",         "mid"));

        // Additional river fish pack
        sungaiList.add(new Fish("Ikan Lele Sungai",      650,   18, "Common",    "Sungai/river_catfish.png",       "shallow"));
        sungaiList.add(new Fish("Ikan Cupang Mahkota",  1250,    5, "Rare",      "Sungai/crown_betta.png",         "shallow"));
        sungaiList.add(new Fish("Ikan Sepat Rawa",       500,    9, "Common",    "Sungai/swamp_gourami.png",       "shallow"));
        sungaiList.add(new Fish("Ikan Berot Sungai",    1400,   11, "Rare",      "Sungai/berot_fish.png",          "mid"));
        sungaiList.add(new Fish("Ikan Lundu Berduri",    750,   14, "Common",    "Sungai/lundu_catfish.png",       "mid"));
        sungaiList.add(new Fish("Ikan Jendil",          1600,    8, "Rare",      "Sungai/jendil_fish.png",         "mid"));
        sungaiList.add(new Fish("Kepiting Sungai",      1850,    6, "Rare",      "Sungai/river_crab.png",          "mid"));
        sungaiList.add(new Fish("Arwana Super Red",     5500,   32, "Legendary", "Sungai/super_red_arowana.png",   "deep"));
        mapDatabase.put("danau", sungaiList);

        // Laut (key: "laut")
        List<Fish> lautList = new ArrayList<>();
        // Existing sea fish
        lautList.add(new Fish("Ikan Mas",               700,   15, "Common",    "Sungai/fish_mas.png",            "shallow"));
        lautList.add(new Fish("Ikan Mujair",            450,   10, "Common",    "Sungai/fish_mujair.png",         "shallow"));
        lautList.add(new Fish("Ikan Hias Angel",        500,   12, "Common",    "Laut/fish_angel.png",            "shallow"));
        lautList.add(new Fish("Udang",                  300,    6, "Common",    "Laut/fish_udang.png",            "shallow"));
        lautList.add(new Fish("Ikan Tuna",            12000,   45, "Rare",      "Laut/fish_tuna.png",             "mid"));
        lautList.add(new Fish("Gurita",                1500,   18, "Rare",      "Laut/fish_gurita.png",           "mid"));
        lautList.add(new Fish("Marlin",               35000,   75, "Legendary", "Laut/fish_marlin.png",           "deep"));
        lautList.add(new Fish("Marlin Emas",          65000,  110, "Legendary", "Laut/fish_marlin_emas.png",      "deep"));
        lautList.add(new Fish("Hiu",                  15000,   55, "Rare",      "Laut/fish_hiu.png",              "deep"));
        lautList.add(new Fish("Kepiting Monster",     25000,   70, "Legendary", "Laut/fish_kepiting_monster.png", "deep"));

        // Additional sea fish pack
        lautList.add(new Fish("Kepiting Karang Arcane",          3750,   10, "Legendary", "Laut/arcane_reef_crab.png",       "mid"));
        lautList.add(new Fish("Blue Tang Samudra",               1100,    7, "Rare",      "Laut/blue_tang.png",              "shallow"));
        lautList.add(new Fish("Ikan Badut Tropis",                500,    4, "Common",    "Laut/clownfish.png",              "shallow"));
        lautList.add(new Fish("Gurita Flapjack",                 1600,   11, "Rare",      "Laut/flapjack_octopus.png",       "deep"));
        lautList.add(new Fish("Kuda Laut Emas",                  3200,    3, "Legendary", "Laut/golden_seahorse.png",        "shallow"));
        lautList.add(new Fish("Pari Biru Laut Dalam",            1850,   28, "Rare",      "Laut/ikan_pari.png",              "deep"));
        lautList.add(new Fish("Lobster Merah",                   2200,   10, "Rare",      "Laut/lobster.png",                "mid"));
        lautList.add(new Fish("Ikan Kupu-Kupu Moncong Panjang",  1350,    6, "Rare",      "Laut/longnose_butterflyfish.png", "shallow"));
        lautList.add(new Fish("Bintang Laut Merah Muda",          450,    4, "Common",    "Laut/pink_sea_star.png",          "shallow"));
        lautList.add(new Fish("Ikan Buntal Berduri",              650,    8, "Common",    "Laut/pufferfish.png",             "mid"));
        lautList.add(new Fish("Lionfish Merah",                  1750,   10, "Rare",      "Laut/red_lionfish.png",           "mid"));
        mapDatabase.put("laut", lautList);
    }

    public static Fish findFishByName(String name) {
        for (List<Fish> list : mapDatabase.values()) {
            for (Fish f : list) {
                if (f.name.equalsIgnoreCase(name)) {
                    return f;
                }
            }
        }
        return null;
    }
}
