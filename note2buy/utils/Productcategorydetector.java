package com.example.note2buy.utils;

import android.util.Log;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Product Category Detector
 *
 * 4-Layer ML Pipeline:
 * 1. Exact dictionary match  → instant, 100% accurate
 * 2. Contains match          → catches compound words
 * 3. Word2Vec ML model       → catches unknown/similar words
 * 4. Levenshtein Distance    → catches typos
 * 5. UNKNOWN                 → not a shopping item
 */
public class Productcategorydetector {

    private static final String TAG              = "CategoryDetector";
    private static final int    VECTOR_DIM       = 64;
    private static final double COSINE_THRESHOLD = 0.35;
    private static final int    LEVEN_MAX        = 2;

    public interface CategoryCallback {
        void onResult(String category);
    }

    // ── STEP 1: Strict exact dictionary ──────────────────────────────────────
    private static final Map<String, String> DICTIONARY = new HashMap<>();

    static {
        // ── Grocery ───────────────────────────────────────────────────────────
        String[] grocery = {
                // Food staples
                "milk","rice","wheat","flour","sugar","salt","oil","butter","bread",
                "egg","eggs","coffee","tea","biscuit","biscuits","noodles","pasta",
                "dal","lentils","ghee","curd","yogurt","paneer","cheese","pickle",
                "sauce","ketchup","cornflour","semolina","oats","cereal","maggi",
                "atta","maida","poha","sooji","mustard","pepper","turmeric","chilli",
                "cumin","coriander","cardamom","cloves","cinnamon","basmati",
                "toor dal","moong dal","chana dal","urad dal","coconut oil","milkshake","fresh juice",
                "sunflower oil","groundnut oil","vinegar","soy sauce","mayonnaise",
                "condensed milk","cream","cocoa powder","baking powder","baking soda",
                "yeast","vermicelli","sabudana","rajma","chhole","kidney beans",
                "soya","peanut butter","jam","honey","protein powder","whey protein",
                "refined oil","mustard oil","sesame oil","rice bran oil","olive oil",
                "coconut milk","tamarind paste","hot sauce","salsa","pesto","hummus","candy","cotton candy",
                // Personal care & hygiene
                "soap","shampoo","toothpaste","detergent","conditioner","kitkat","munch","diary milk","perk","5 star",
                "brush","toothbrush","hairbrush","comb","razor","shaving cream","snickers","galaxy","bounty","gems","horlicks","boost",
                "shaving gel","aftershave","moisturizer","face wash","body wash","complan","milo","bournvita",
                "lotion","sunscreen","deodorant","perfume","cologne","deo","pedia sure","junior horlicks",
                "nail cutter","nail polish","cotton buds","cotton balls","tissue","bourbon","oreo","milybar","wafers","lotty chocopie","treat",
                "sanitary pad","sanitary napkin","tampon","diapers","baby powder","nabati","marie gold","50 50","good day","maska chaska","milk biscuit",
                "talcum powder","hair oil","hair dye","hair color","face cream","sunfeast","hakka noodles","maggie","semiya","vermicilli",
                "eye cream","lip balm","chapstick","hand wash","hand sanitizer","yippee","top ramen",
                "face mask","toner","serum","eye liner","kajal","blusher",
                "foundation","compact","lipstick","nail paint","remover",
                // Household cleaning
                "floor cleaner","toilet cleaner","bathroom cleaner","dishwash",
                "dishwasher","scrub","sponge","mop","broom","dustpan","garbage bag",
                "zip lock","aluminium foil","cling wrap","tissue paper",
                "toilet paper","paper towel","napkin","wet wipes","phenyl",
                "bleach","disinfectant","air freshener","room freshener","camphor",
                "mothball","insect repellent","mosquito repellent","cockroach spray",
                "rat poison","pest control","glass cleaner","surface cleaner","chocolate",
                // Baby products
                "baby food","baby formula","baby soap","baby shampoo","baby lotion",
                "baby wipes","baby diapers","baby powder","baby oil","baby cream",
                // Pet products
                "pet food","dog food","cat food","pet shampoo","pet soap","cashew nut",
                // Other grocery
                "matchbox","lighter","candle","agarbatti","incense","pooja items","rava",
                "camphor","sambrani","dhoop","battery","torch","bulb","tube light","vendhayam","fenugreek","cumin seeds"
        };
        for (String s : grocery) DICTIONARY.put(s, "Grocery");

        // ── Fruits ────────────────────────────────────────────────────────────
        String[] fruits = {
                "apple","banana","mango","grapes","orange","papaya","watermelon",
                "pomegranate","pineapple","guava","strawberry","lemon","lime",
                "coconut","cherry","kiwi","pear","plum","peach","apricot","fig",
                "dates","blueberry","raspberry","jackfruit","litchi","sapota",
                "custard apple","dragon fruit","avocado","passion fruit",
                "gooseberry","mulberry","tamarind","amla","starfruit","persimmon",
                "melon","cantaloupe","honeydew","nectarine","tangerine","clementine",
                "grapefruit","kumquat","longan","rambutan","mangosteen","durian"
        };
        for (String s : fruits) DICTIONARY.put(s, "Fruits");

        // ── Vegetables ────────────────────────────────────────────────────────
        String[] vegetables = {
                "tomato","onion","potato","carrot","cabbage","spinach","brinjal",
                "eggplant","cucumber","capsicum","beans","peas","ladyfinger","okra",
                "cauliflower","broccoli","beetroot","radish","garlic","ginger",
                "corn","mushroom","pumpkin","zucchini","turnip","yam","taro",
                "drumstick","raw banana","bitter gourd","ridge gourd","bottle gourd",
                "snake gourd","cluster beans","broad beans","green chilli",
                "curry leaves","mint","fenugreek","leek","asparagus","celery",
                "parsley","spring onion","sweet potato","lotus stem","colocasia",
                "artichoke","brussels sprouts","kale","bok choy","watercress",
                "arugula","fennel","kohlrabi","celeriac","parsnip","jicama","chayote"
        };
        for (String s : vegetables) DICTIONARY.put(s, "Vegetables");

        // ── Sweets ────────────────────────────────────────────────────────────
        String[] sweets = {
                "cake","halwa","ladoo","laddu","barfi","burfi",
                "rasgulla","jalebi","peda","cookie","cookies",
                "brownie","pudding","kheer","payasam","mysorepa","kalakand",
                "sandesh","rasmalai","kulfi","gulab jamun","motichoor","soan papdi",
                "chikki","mithai","sweet","sweets","toffee",
                "truffle","fudge","macaron","cheesecake","tiramisu","gajar halwa",
                "moong dal halwa","besan ladoo","coconut ladoo","til ladoo",
                "kaju katli","atta halwa","suji halwa","pinni","gujiya","modak",
               "rabri","mawa","khoya","zarda","shahi tukda","phirni",
                "nougat","praline","marzipan","fondant","brittle"
        };
        for (String s : sweets) DICTIONARY.put(s, "Sweets");

        // ── Bakery & Fast Food ────────────────────────────────────────────────
        String[] bakery = {
                "pizza","burger","sandwich","hotdog","hot dog","wrap","roll",
                "frankie","kathi roll","shawarma","kebab","kabab","tikka",
                "tandoori","biryani","fried rice","ramen","sushi","taco","burrito",
                "nachos","quesadilla","falafel","pita","croissant","bagel","muffin",
                "cupcake","donut","doughnut","waffle","pancake","crepe","french toast",
                "toast","garlic bread","focaccia","ciabatta","baguette","sourdough",
                "naan","roti","paratha","puri","bhatura","kulcha","dosa","idli",
                "vada","uttapam","appam","spring roll","samosa","kachori","puff",
                "patty","cutlet","pakora","bajji","bonda","medu vada","pav bhaji",
                "vada pav","bhel puri","pani puri","chaat","aloo tikki","chole bhature",
                "butter chicken","chicken tikka","mutton curry","fish fry",
                "prawn curry","egg curry","paneer butter masala","palak paneer",
                "matar paneer","mac and cheese","grilled cheese","club sandwich",
                "french fries","onion rings","chicken wings","chicken nuggets",
                "fish fingers","calzone","lasagne","lasagna","risotto","gnocchi",
                "ravioli","pho","pad thai","dim sum","dumpling","gyoza","tempura",
                "sashimi","pepperoni","margherita","bbq chicken","cheese pizza",
                "enchilada","fajita","chimichanga","tamale","empanada","arepa",
                "pasta bake","corn dog","hot wings","fish taco","breakfast burrito",
                "egg roll","wonton","baozi","satay","laksa","tom yum"
        };
        for (String s : bakery) DICTIONARY.put(s, "Bakery & Fast Food");

        // ── Medicine ──────────────────────────────────────────────────────────
        String[] medicine = {
                "tablet","tablets","medicine","syrup","capsule","capsules",
                "paracetamol","crocin","bandage","dettol","ointment","inhaler",
                "multivitamin","antibiotic","sanitizer","strip","glucose",
                "thermometer","oximeter","antacid","ibuprofen","aspirin","cetrizine",
                "disprin","vicks","volini","moov","first aid","syringe","injection",
                "antihistamine","nasal spray","eye drops","ear drops","vitamin c",
                "vitamin d","vitamin b","vitamin e","zinc tablet","iron tablet",
                "calcium tablet","bp monitor","glucometer","pulse oximeter",
                "nebulizer","heating pad","ice pack","surgical mask","cotton",
                "gauze","antiseptic","betadine","savlon","boroline","burnol",
                "soframycin","lacto calamine","cetaphil","digene","eno","gelusil",
                "pantoprazole","omeprazole","ranitidine","metformin","insulin",
                "cough syrup","cold tablet","fever tablet","pain relief","analgesic",
                "probiotic","prebiotic","blood pressure tablet","cholesterol tablet",
                "vitamin","vitamins","multivitamins","supplement","supplements",
                "omega","fish oil","zinc","magnesium","potassium","sodium",
                "amoxicillin","azithromycin","ciprofloxacin","metronidazole",
                "doxycycline","clindamycin","erythromycin","penicillin",
                "prednisolone","dexamethasone","hydrocortisone","betamethasone"
        };
        for (String s : medicine) DICTIONARY.put(s, "Medicine");

        // ── Fashion ───────────────────────────────────────────────────────────
        String[] fashion = {
                "shirt","tshirt","t-shirt","saree","sari","dress","jeans","pants",
                "trouser","trousers","kurta","kurti","leggings","salwar","dupatta",
                "shoes","sandals","chappal","socks","belt","bag","handbag","watch",
                "jacket","sweater","hoodie","cap","hat","earrings","necklace",
                "bracelet","ring","scarf","tie","blazer","suit","skirt","blouse",
                "shorts","tracksuit","dhoti","lungi","shawl","purse","wallet",
                "sunglasses","slippers","heels","boots","sneakers","loafers",
                "backpack","clutch","innerwear","underwear","bra","vest","gloves",
                "stockings","tights","jumpsuit","romper","palazzo","churidar",
                "anarkali","lehenga","sherwani","polo shirt","tank top","camisole",
                "nightgown","pajama","sports bra","yoga pants","gym shorts",
                "jersey","sweatshirt","sweatpants","cargo pants","chinos",
                "pencil skirt","maxi skirt","mini skirt","bodycon dress","sundress",
                "evening gown","saree blouse","petticoat","cufflinks","brooch",
                "anklet","toe ring","nose ring","bangles","kada","chain","pendant",
                "studs","hoops","leather jacket","denim jacket","bomber jacket",
                "trench coat","overcoat","raincoat","windbreaker","parka","peacoat",
                "waistcoat","cardigan","poncho","shrug","bolero","cape","stole",
                "muffler","beanie","beret","fedora","bucket hat","baseball cap",
                "turban","pagdi","hijab","flip flops","mules","clogs","espadrilles",
                "wedges","platforms","stilettos","kitten heels","block heels",
                "ankle boots","knee boots","rain boots","hiking boots","oxfords",
                "derbies","brogues","moccasins","ballet flats","formal shoes"
        };
        for (String s : fashion) DICTIONARY.put(s, "Fashion");
    }

    // ── STEP 3: Word2Vec semantic clusters ────────────────────────────────────
    private static final Map<String, List<String>> SEMANTIC_CLUSTERS
            = new HashMap<>();

    static {
        SEMANTIC_CLUSTERS.put("Grocery", Arrays.asList(
                "milk","dairy","cream","butter","ghee","curd","yogurt","cheese",
                "rice","wheat","flour","grain","cereal","oats","barley","starch",
                "sugar","salt","spice","oil","fat","margarine","shortening",
                "bread","loaf","bun","biscuit","cracker","wafer",
                "egg","legume","dal","lentil","bean","pulse","soya","tofu",
                "coffee","tea","cocoa","beverage","drink","juice",
                "sauce","ketchup","pickle","chutney","jam","honey","syrup","vinegar",
                "noodle","pasta","vermicelli","macaroni","semolina",
                "soap","detergent","shampoo","toothpaste","cleanser","hygiene",
                "brush","comb","razor","shaving","moisturizer","face wash",
                "body wash","lotion","sunscreen","deodorant","perfume","cologne",
                "personal","care","grooming","cosmetic","beauty","skin","hair",
                "oral","dental","cleaning","household","laundry","washing",
                "spice","pepper","turmeric","cumin","coriander","cardamom","clove",
                "mustard","ginger","garlic","chilli","herb","seasoning","masala",
                "baby","pet","candle","matchbox","lighter","incense","pooja"
        ));

        SEMANTIC_CLUSTERS.put("Fruits", Arrays.asList(
                "apple","mango","banana","orange","grape","berry","cherry","plum",
                "peach","pear","apricot","fig","date","lemon","lime","citrus",
                "tropical","fresh","ripe","sweet","juicy","fruit","orchard",
                "pineapple","papaya","guava","watermelon","melon","cantaloupe",
                "strawberry","blueberry","raspberry","blackberry","gooseberry",
                "pomegranate","coconut","jackfruit","litchi","kiwi","avocado",
                "dried","frozen","organic","seasonal","exotic"
        ));

        SEMANTIC_CLUSTERS.put("Vegetables", Arrays.asList(
                "tomato","potato","onion","garlic","ginger","carrot","beetroot",
                "radish","turnip","yam","taro","corn","peas","bean",
                "spinach","kale","cabbage","broccoli","cauliflower",
                "lettuce","salad","green","leafy","herb","mint","coriander",
                "brinjal","eggplant","capsicum","okra","ladyfinger",
                "zucchini","pumpkin","gourd","squash","cucumber","celery",
                "mushroom","asparagus","leek","fennel","artichoke",
                "vegetable","veggie","greens","produce","garden","organic","fresh",
                "root","tuber","bulb","stem","leaf","flower","seed","pod"
        ));

        SEMANTIC_CLUSTERS.put("Sweets", Arrays.asList(
                "sweet","candy","chocolate","sugar","dessert","confection","treat",
                "cake","pastry","cookie","brownie","muffin","cupcake","donut",
                "pudding","custard","mousse","tiramisu",
                "halwa","ladoo","barfi","jalebi","rasgulla","gulab","kheer",
                "payasam","kulfi","icecream","frozen","gelato","sorbet","sherbet",
                "toffee","caramel","fudge","truffle","praline","nougat","marzipan",
                "cheesecake","eclair","macaron","crepe","waffle","pancake",
                "lollipop","gummy","licorice",
                "chikki","soan","peda","kaju","sandesh","rasmalai","rabri",
                "mithai","mishti","meetha","gujiya","modak","pinni","besan",
                "coconut","til","sesame","mawa","khoya","condensed","rich","indulgent"
        ));

        SEMANTIC_CLUSTERS.put("Bakery & Fast Food", Arrays.asList(
                "pizza","burger","sandwich","wrap","roll","hotdog","taco","burrito",
                "kebab","shawarma","falafel","sushi","ramen","noodle","fried","rice",
                "biryani","tandoori","tikka","curry","masala","gravy","roast",
                "dosa","idli","vada","samosa","pakora","bhaji","bajji","bonda",
                "naan","roti","paratha","puri","kulcha","bhatura","chapati","flatbread",
                "bread","baguette","croissant","bagel","ciabatta","focaccia","sourdough",
                "pasta","lasagne","ravioli","gnocchi","risotto","paella","moussaka",
                "dumpling","gyoza","tempura","spring","roll","dim","sum",
                "pav","vada","bhel","pani","chaat","aloo","tikki","papdi",
                "chicken","mutton","fish","prawn","meat","seafood","grilled",
                "fried","baked","roasted","steamed","fast","food","junk","snack",
                "street","cafe","restaurant","takeaway","pepperoni","calzone",
                "nachos","enchilada","fajita","tamale","empanada","arepa",
                "pho","laksa","tom","yum","pad","thai","miso","ramen","udon",
                "waffle","pancake","french","toast","crepe","omelet","frittata",
                "onion","ring","nugget","wing","strip","tender","patty"
        ));

        SEMANTIC_CLUSTERS.put("Medicine", Arrays.asList(
                "tablet","capsule","pill","medicine","drug","pharmaceutical","medication",
                "syrup","liquid","suspension","drops","spray","inhaler","cream",
                "ointment","gel","lotion","balm","patch","injection","syringe",
                "antibiotic","antiviral","analgesic","antipyretic","antacid",
                "antihistamine","decongestant","expectorant","antidepressant",
                "paracetamol","ibuprofen","aspirin","crocin","disprin","combiflam",
                "vicks","cetrizine","loratadine","omeprazole","pantoprazole","eno",
                "metformin","insulin","thyroid","vitamin","mineral","supplement",
                "calcium","iron","zinc","omega","bandage","plaster","gauze","cotton",
                "antiseptic","dettol","savlon","betadine","thermometer","oximeter",
                "glucometer","nebulizer","bp","monitor","health","wellness","pharmacy",
                "healing","treatment","cure","relief","pain","fever","cold","cough","flu"
        ));

        SEMANTIC_CLUSTERS.put("Fashion", Arrays.asList(
                "shirt","tshirt","blouse","top","tank","camisole","polo",
                "dress","gown","frock","maxi","midi","mini","bodycon","sundress",
                "pants","jeans","trousers","chinos","leggings","tights","jeggings",
                "skirt","pencil","flared","pleated","tiered","asymmetric",
                "shorts","bermuda","capri","culottes","palazzo","dhoti","lungi",
                "saree","sari","lehenga","ghagra","anarkali","churidar","salwar","kameez",
                "kurta","kurti","sherwani","bandhgala","nehru",
                "jacket","blazer","suit","coat","overcoat","trench","parka","windbreaker",
                "sweater","cardigan","hoodie","sweatshirt","pullover","turtleneck",
                "shoes","sandals","heels","boots","sneakers","loafers","oxfords",
                "slippers","chappal","flip","flops","wedges","platforms","stilettos",
                "bag","handbag","purse","clutch","tote","backpack","satchel",
                "watch","ring","necklace","bracelet","earrings","anklet","bangles",
                "belt","scarf","stole","dupatta","shawl","muffler","tie","cufflinks",
                "hat","cap","beanie","beret","fedora","turban","hijab","headband",
                "sunglasses","goggles","glasses","frames","eyewear",
                "innerwear","underwear","bra","vest","swimwear","bikini","sportswear",
                "fabric","cotton","silk","wool","linen","denim","leather","suede","velvet",
                "fashion","style","trend","designer","brand","outfit","apparel","clothing",
                "wear","attire","garment","textile","costume","wardrobe"
        ));
    }

    // ── Word2Vec model ────────────────────────────────────────────────────────
    private static final Map<String, double[]> CATEGORY_PROTOTYPES = new HashMap<>();
    private static boolean modelTrained = false;

    // ── Get word vector using character n-grams ───────────────────────────────
    private static double[] getWordVector(String word) {
        double[] vector = new double[VECTOR_DIM];
        String   padded = "<" + word.toLowerCase() + ">";
        int      total  = 0;

        for (int n = 2; n <= 4; n++) {
            for (int i = 0; i <= padded.length() - n; i++) {
                String ngram = padded.substring(i, i + n);
                int    hash  = ngram.hashCode();

                for (int d = 0; d < VECTOR_DIM; d++) {
                    long seed = (long) hash * 6364136223846793005L + d;
                    vector[d] += (seed >> 33) > 0 ? 1.0 / (n * n) : -1.0 / (n * n);
                }
                total++;
            }
        }

        // Normalize
        double norm = 0;
        for (double v : vector) norm += v * v;
        norm = Math.sqrt(norm);
        if (norm > 0)
            for (int i = 0; i < VECTOR_DIM; i++) vector[i] /= norm;

        return vector;
    }

    // ── Cosine similarity ─────────────────────────────────────────────────────
    private static double cosineSimilarity(double[] v1, double[] v2) {
        double dot = 0, n1 = 0, n2 = 0;
        for (int i = 0; i < VECTOR_DIM; i++) {
            dot += v1[i] * v2[i];
            n1  += v1[i] * v1[i];
            n2  += v2[i] * v2[i];
        }
        if (n1 == 0 || n2 == 0) return 0;
        return dot / (Math.sqrt(n1) * Math.sqrt(n2));
    }

    // ── Train model ───────────────────────────────────────────────────────────
    private static void trainModel() {
        if (modelTrained) return;
        Log.d(TAG, "Training Word2Vec model...");

        for (Map.Entry<String, List<String>> entry : SEMANTIC_CLUSTERS.entrySet()) {
            String       category  = entry.getKey();
            List<String> words     = entry.getValue();
            double[]     prototype = new double[VECTOR_DIM];

            for (String word : words) {
                double[] wv = getWordVector(word);
                for (int i = 0; i < VECTOR_DIM; i++) prototype[i] += wv[i];
            }

            // Average + normalize
            double norm = 0;
            for (int i = 0; i < VECTOR_DIM; i++) {
                prototype[i] /= words.size();
                norm += prototype[i] * prototype[i];
            }
            norm = Math.sqrt(norm);
            if (norm > 0)
                for (int i = 0; i < VECTOR_DIM; i++) prototype[i] /= norm;

            CATEGORY_PROTOTYPES.put(category, prototype);
        }

        modelTrained = true;
        Log.d(TAG, "Model trained!");
    }

    // ── Levenshtein distance ──────────────────────────────────────────────────
    private static int levenshteinDistance(String a, String b) {
        int m = a.length(), n = b.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 0; i <= m; i++) dp[i][0] = i;
        for (int j = 0; j <= n; j++) dp[0][j] = j;
        for (int i = 1; i <= m; i++)
            for (int j = 1; j <= n; j++)
                dp[i][j] = a.charAt(i-1) == b.charAt(j-1)
                        ? dp[i-1][j-1]
                        : 1 + Math.min(dp[i-1][j-1],
                        Math.min(dp[i-1][j], dp[i][j-1]));
        return dp[m][n];
    }

    // ── MAIN PREDICT ──────────────────────────────────────────────────────────
    private static String predict(String input) {
        input = input.trim().toLowerCase();

        // Step 1: Exact dictionary match
        if (DICTIONARY.containsKey(input)) {
            Log.d(TAG, "Exact: " + input + " → " + DICTIONARY.get(input));
            return DICTIONARY.get(input);
        }

        // Step 2: Contains match (5+ chars only)
        if (input.length() >= 5) {
            for (Map.Entry<String, String> e : DICTIONARY.entrySet()) {
                String key = e.getKey();
                if (key.length() >= 5) {
                    if (input.contains(key) || key.contains(input)) {
                        Log.d(TAG, "Contains: " + input + " → " + e.getValue());
                        return e.getValue();
                    }
                }
            }
        }

        // Step 3: Word2Vec cosine similarity
        trainModel();
        double[] inputVec     = getWordVector(input);
        String   bestCategory = "UNKNOWN";
        double   bestSim      = 0;

        for (Map.Entry<String, double[]> e : CATEGORY_PROTOTYPES.entrySet()) {
            double sim = cosineSimilarity(inputVec, e.getValue());
            Log.d(TAG, input + " vs " + e.getKey()
                    + " = " + String.format("%.3f", sim));
            if (sim > bestSim) {
                bestSim      = sim;
                bestCategory = e.getKey();
            }
        }

        if (bestSim >= COSINE_THRESHOLD) {
            Log.d(TAG, "Word2Vec: " + input + " → " + bestCategory);
            return bestCategory;
        }

        // Step 4: Levenshtein typo correction
        int    bestDist = Integer.MAX_VALUE;
        String levenCat = "UNKNOWN";

        for (Map.Entry<String, String> e : DICTIONARY.entrySet()) {
            String key = e.getKey();
            if (key.contains(" ")) continue;
            if (Math.abs(input.length() - key.length()) > 2) continue;
            int dist = levenshteinDistance(input, key);
            if (dist < bestDist) {
                bestDist = dist;
                levenCat = e.getValue();
            }
        }

        if (bestDist <= LEVEN_MAX) {
            Log.d(TAG, "Levenshtein: " + input + " → " + levenCat);
            return levenCat;
        }

        return "UNKNOWN";
    }

    // ── PUBLIC ASYNC ─────────────────────────────────────────────────────────
    public static void detectCategory(String name, CategoryCallback callback) {
        if (name == null || name.trim().isEmpty()) {
            callback.onResult("UNKNOWN");
            return;
        }
        new Thread(() -> callback.onResult(predict(name))).start();
    }

    // ── PUBLIC SYNC ──────────────────────────────────────────────────────────
    public static String detectCategorySync(String name) {
        if (name == null || name.trim().isEmpty()) return "UNKNOWN";
        return predict(name);
    }
}