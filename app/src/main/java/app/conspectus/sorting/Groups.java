package app.conspectus.sorting;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The topics the phone can recognise by itself, and the words that point to them. None of them is a group until a reel lands in it.
 * Add words here to improve sorting.
 */
public final class Groups {
    /** Where a reel waits when nothing says what it is about. */
    public static final String UNSORTED = "To sort";

    /** For looks back and personal moments. Any clearer topic wins, as a recap of films belongs with the films. */
    static final String PERSONAL = "Life";

    /** Too broad to help in a name or a tag when the group already says it. */
    static final Set<String> GENERIC = set("travel traveling travelling traveller traveler food foodie fitness fashion style tech money music motivation motivational funny meme memes app apps learn learning home eat eating");

    /** A topic by GroupNames.key of its name. */
    private static final Map<String, String> TOPIC_OF_KEY = new HashMap<String, String>();
    static final Map<String, String> WORD_GROUP = new HashMap<String, String>();
    static final Set<String> PLACES = new HashSet<String>();
    static final Set<String> TRIP_WORDS = set("trip travel tour trek trekking hike itinerary guide hotel hotels stay stays resort hostel homestay camping roadtrip vacation holiday honeymoon flight visa places backpacking beach waterfall");
    static final Set<String> FILLER = set("a an the and or but of to in on at for from with by is are was were be been am i me my we our you your he she they them his her their it its this that these those"
        + " going go goes went gone visiting visit someone somebody guy girl man woman person people friend friends reel reels video insta instagram about how what when where which who why very really so just some"
        + " like into out up as if can could will would should do does did doing has have had get got getting there here then than too also all any more most one near"
        + " pov breaking news under over youre theyre finally wait watch link bio follow dm part must save share comment like tag viral trending explore fyp foryou foryoupage reelsinstagram explorepage instagood instadaily"
        + " ka ki ke ko se mein hai hain aur ek ye yeh wo woh kaise kya tha thi");

    static {
        topic("Meme", "meme memes dankmemes memepage dank shitpost");
        topic("Anime", "anime manga otaku naruto boruto luffy onepiece zoro goku dragonball demonslayer tanjiro jujutsu jujutsukaisen gojo sasuke itachi attackontitan deathnote ghibli cosplay animeedit crunchyroll cartoon cartoons animation doraemon shinchan pokemon pikachu saitama onepunchman garou baki jojo chainsawman denji アニメ 漫画");
        topic("Movies", "movie movies film films cinema bollywood hollywood tollywood netflix webseries trailer actor actress marvel mcu avengers dceu starwars harrypotter");
        topic("Gaming", "gaming gamer gamers gameplay bgmi chess pubg freefire minecraft valorant gta playstation ps5 xbox fortnite esports");
        topic("Cars", "car cars bike bikes supercar supercars motorcycle motorbike superbike bmw audi mercedes porsche ferrari lamborghini thar mustang jdm");
        topic("Sports", "cricket football kohli dhoni messi ronaldo ipl fifa worldcup basketball badminton tennis kabaddi boxing ufc wwe olympics");
        topic("Pets", "cat cats dog dogs puppy puppies kitten kittens pet pets doggo");
        topic("Art", "art artist drawing sketch painting calligraphy illustration tattoo photography portrait portraits");
        topic("Travel", "trip travel traveling travelling traveller traveler tour tourist trek trekking hike hiking itinerary hotel hotels resort hostel homestay camping camp roadtrip vacation holiday holidays honeymoon flight flights airport visa passport backpacking beach beaches waterfall mountain mountains pahad snowfall island sightseeing ghumne yatra train temple fort safari tunnel traffic roads bridge यात्रा शिमला मनाली गोवा हिमाचल कश्मीर लद्दाख");
        topic("Food", "food foodie recipe recipes cook cooking bake baking cafe restaurant restaurants dhaba biryani paneer pizza burger momos momo dosa chaat maggi cake dessert breakfast lunch dinner snack snacks chicken curry noodles pasta chai tea coffee thali khana eat eating spicy sweet mithai kitchen airfryer dish chutney sandwich salad smoothie crispy soup brownies homemade vada रेसिपी पनीर मसाला खाना");
        topic("Fitness", "fitness gym workout workouts exercise exercises abs cardio yoga pushup pushups pullups squat squats deadlift muscle protein weightloss fat diet running run marathon stretching stretch kasrat bulking cutting biceps chest posture pilates calories");
        topic("Style", "fashion style outfit outfits dress saree lehenga kurta shirt sneakers shoes jeans makeup skincare skin hair hairstyle haircut beard mehndi nails lipstick serum sunscreen perfume jewellery jewelry grooming thrift");
        topic("Tech", "tech ai chatgpt claude gemini coding code programming python java javascript android iphone app apps website websites laptop phone gadget gadgets software developer excel shortcut shortcuts prompt prompts robot pc camera");
        topic("Money", "money finance invest investing investment stock stocks sip mutual fund funds trading crypto bitcoin tax saving savings salary budget loan credit business startup income sidehustle freelancing realestate paisa insurance");
        topic("Learning", "learn learning study studying exam exams upsc jee neet english vocabulary grammar history science math maths book books course courses facts fact career interview resume college university lecture tutorial psychology language nasa planet galaxy");
        topic("Home", "house decor interior room bedroom diy furniture garden gardening plants plant cleaning organize organizing storage craft crafts balcony lamp paint plumber leaking");
        topic("Music", "music song songs singing singer guitar piano dance dancing choreography cover lyrics spotify concert rap beat gaana bhajan dj");
        topic("Funny", "funny comedy joke jokes prank standup hilarious lol roast mazak");
        topic("Relationships", "relationship relationships breakup heartbreak heartbroken partner dating boundaries situationship lonely loneliness friendship healing pyaar pyar mohabbat shayari प्यार दिल मोहब्बत");
        topic("Health", "health mentalhealth anxiety depression therapy therapist doctor doctors dengue fever symptoms disease diabetes vitamin vitamins medicine vinegar detox cpr");
        topic("News", "election elections petrol diesel parliament verdict verdicts headlines");
        topic("Jobs", "job jobs hiring vacancy vacancies recruitment freshers internship");
        topic("Parenting", "parenting baby babies toddler toddlers newborn pregnancy tantrum tantrums");
        topic("Wedding", "wedding bride groom haldi sangeet shaadi engagement");
        topic("Spiritual", "spiritual spirituality bhakti hanuman chalisa aarti krishna ganesha mahadev jagannath puja pooja gurbani zodiac horoscope astrology retrograde rashifal भक्ति हनुमान");
        topic("Animals", "animal animals wildlife tiger tigers elephant elephants leopard snake snakes");
        topic(PERSONAL, "photodump throwback grief");
        topic("Motivation", "motivation motivational inspire inspiring inspiration mindset success discipline habits habit quotes quote goals productivity meditation mindfulness");

        for (String p : ("atal,rohtang,sissu,keylong,jibhi,tirthan,triund,kufri,chail,kasauli,narkanda,chitkul,kinnaur,lansdowne,chopta,tungnath,mukteshwar,almora,kausani,zanskar,pangong,nubra,sonmarg,gangotri,yamunotri,dwarka,somnath,khajuraho,tirupati,rameswaram,kanyakumari,vagamon,thekkady,ziro,"
            + "shimla,manali,goa,kashmir,srinagar,gulmarg,pahalgam,leh,ladakh,spiti,kasol,dharamshala,mcleodganj,dalhousie,kullu,himachal,uttarakhand,rishikesh,haridwar,mussoorie,nainital,dehradun,auli,kedarnath,badrinath,jaipur,udaipur,jaisalmer,jodhpur,pushkar,rajasthan,agra,varanasi,lucknow,ayodhya,delhi,gurgaon,noida,mumbai,pune,lonavala,mahabaleshwar,alibaug,bangalore,bengaluru,mysore,mysuru,coorg,hampi,gokarna,chikmagalur,ooty,kodaikanal,chennai,pondicherry,puducherry,hyderabad,kerala,munnar,alleppey,wayanad,kochi,varkala,kolkata,darjeeling,sikkim,gangtok,meghalaya,shillong,cherrapunji,assam,guwahati,kaziranga,tawang,arunachal,nagaland,andaman,lakshadweep,gujarat,ahmedabad,kutch,amritsar,chandigarh,indore,bhopal,odisha,"
            + "india,nepal,kathmandu,pokhara,bhutan,srilanka,maldives,dubai,thailand,bangkok,phuket,krabi,bali,indonesia,vietnam,hanoi,singapore,malaysia,japan,tokyo,kyoto,osaka,korea,seoul,china,turkey,istanbul,cappadocia,georgia,tbilisi,baku,egypt,cairo,kenya,paris,france,london,scotland,switzerland,zurich,interlaken,italy,rome,venice,milan,spain,barcelona,greece,santorini,amsterdam,iceland,norway,germany,berlin,prague,portugal,lisbon,austria,vienna,budapest,europe,york,california,hawaii,canada,toronto,australia,sydney,zealand").split(",")) PLACES.add(p);
    }

    /** What the picture labeller calls things, per group. Only telling things: a person or the sky says nothing. */
    private static final Map<String, String> THING_GROUP = new HashMap<String, String>();
    private static final int MIN_THINGS = 2;

    static {
        things("Travel", "Mountain,Beach,Glacier,Waterfall,Lake,River,Camping,Backpacking,Airplane,Airliner,Desert,Castle,Palace,Monument,Canyon,Vacation,Ruins,Snorkeling,Rafting,Lighthouse,Himalayan,Dune,Volcano,Sled,Skiing,Passport,Cliff");
        things("Food", "Food,Cuisine,Meal,Pizza,Cake,Bread,Coffee,Cappuccino,Fast food,Vegetable,Fruit,Juice,Cheeseburger,Hot dog,Sushi,Couscous,Pie,Gelato,Lunch,Supper,Bento,Pho,Cookie,Icing,Cookware and bakeware,Eating,Menu");
        things("Fitness", "Muscle,Gymnastics,Marathon,Running");
        things("Style", "Dress,Sari,Lipstick,Eyelash,Jewellery,Necklace,Bangle,Bracelet,Sneakers,Handbag,Gown,Nail,Denim,Outerwear");
        things("Tech", "Computer,Mobile phone,Web page,Television");
        things("Learning", "Whiteboard,Blackboard,School,Class");
        things("Home", "Couch,Cabinetry,Bedroom,Curtain,Pillow,Shelf,Flowerpot,Lampshade,Countertop,Bathroom,Loveseat");
        things("Pets", "Cat,Dog,Pet");
        things("Cars", "Car,Vehicle,Motorcycle,Bumper,Tire,Wheel");
        things("Music", "Musical instrument,Piano,Concert,Singer,Dance,Musician,Deejay,Song,Musical");
    }

    private static void things(String group, String names) { for (String n : names.split(",")) THING_GROUP.put(n, group); }

    /** The group most of these things point to, or null. One thing alone is too weak a hint, and so is a tie. */
    static String ofThings(List<String> things) {
        Map<String, Integer> count = new HashMap<String, Integer>();
        for (String t : things) if (THING_GROUP.containsKey(t)) count.merge(THING_GROUP.get(t), 1, Integer::sum);
        String best = null;
        int top = MIN_THINGS - 1;
        for (Map.Entry<String, Integer> e : count.entrySet()) {
            if (e.getValue() > top) { top = e.getValue(); best = e.getKey(); }
            else if (e.getValue() == top) best = null;
        }
        return best;
    }

    private Groups() {}

    /** The topic a group's name stands for, e.g. Style for "Fashion", or null. */
    static String topicNamed(String group) {
        String topic = TOPIC_OF_KEY.get(GroupNames.key(group));
        if (topic != null) return topic;
        String word = group.toLowerCase(Locale.ROOT);
        return GENERIC.contains(word) ? WORD_GROUP.get(word) : null;
    }

    private static void topic(String name, String words) {
        TOPIC_OF_KEY.put(GroupNames.key(name), name);
        for (String w : words.split(" ")) if (!WORD_GROUP.containsKey(w)) WORD_GROUP.put(w, name);
    }
    private static Set<String> set(String s) { return new HashSet<String>(Arrays.asList(s.split(" "))); }
}
