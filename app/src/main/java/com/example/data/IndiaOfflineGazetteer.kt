package com.example.data

import com.example.model.FacilityCategory
import com.example.model.GeoMath
import com.example.model.GeoPoint
import com.example.model.ShelterPoint
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class IndiaLocationHub(
    val id: String,
    val name: String,
    val state: String,
    val lat: Double,
    val lon: Double,
    val regionTag: String,
    val nearbyLandmark: String,
    val isCoastal: Boolean,
)

object IndiaOfflineGazetteer {

    // Comprehensive pan-India coastal, district, suburban & inland hubs across all 28 States & 8 UTs
    val allIndiaHubs: List<IndiaLocationHub> = listOf(
        // Odisha
        IndiaLocationHub("puri", "Puri", "Odisha", 19.7983, 85.8249, "East Coast", "Jagannath Temple & Marine Drive", true),
        IndiaLocationHub("bhubaneswar", "Bhubaneswar", "Odisha", 20.2961, 85.8245, "East India", "Master Canteen & Railway Station", false),
        IndiaLocationHub("cuttack", "Cuttack", "Odisha", 20.4625, 85.8830, "East India", "Barabati Stadium & Badambadi", false),
        IndiaLocationHub("paradip", "Paradip", "Odisha", 20.2644, 86.6788, "East Coast", "Paradip Port & Sandhakuda Jetty", true),
        IndiaLocationHub("gopalpur", "Gopalpur-on-Sea", "Odisha", 19.2589, 84.9062, "East Coast", "Gopalpur Lighthouse & Beach Road", true),
        IndiaLocationHub("berhampur", "Brahmapur (Berhampur)", "Odisha", 19.3150, 84.7941, "East India", "Kamapalli & Railway Station", false),
        IndiaLocationHub("balasore", "Balasore", "Odisha", 21.4934, 86.9135, "East Coast", "Chandipur Coast & Station Square", true),
        IndiaLocationHub("bhadrak", "Bhadrak", "Odisha", 21.0574, 86.4963, "East Coast", "Dhamra Port Road & Bypass", true),
        IndiaLocationHub("kendrapara", "Kendrapara", "Odisha", 20.4995, 86.4211, "East Coast", "Bhitarkanika Gate & Tinimuhani", true),
        IndiaLocationHub("rourkela", "Rourkela", "Odisha", 22.2604, 84.8536, "East India", "Ambagan & Steel Township", false),
        IndiaLocationHub("sambalpur", "Sambalpur", "Odisha", 21.4669, 83.9812, "East India", "Hirakud Dam & Khetrajpur", false),

        // West Bengal
        IndiaLocationHub("kolkata", "Kolkata", "West Bengal", 22.5726, 88.3639, "East India", "Howrah Bridge & Esplanade", false),
        IndiaLocationHub("howrah", "Howrah", "West Bengal", 22.5958, 88.2636, "East India", "Howrah Station & Shibpur", false),
        IndiaLocationHub("digha", "Digha", "West Bengal", 21.6295, 87.5522, "East Coast", "Digha Mohana Fishing Harbour", true),
        IndiaLocationHub("haldia", "Haldia", "West Bengal", 22.0667, 88.0698, "East Coast", "Haldia Dock Complex", true),
        IndiaLocationHub("sagar_island", "Sagar Island (Gangasagar)", "West Bengal", 21.6526, 88.0753, "East Coast", "Kapil Muni Ashram & Kachuberia Jetty", true),
        IndiaLocationHub("kakdwip", "Kakdwip", "West Bengal", 21.8760, 88.1853, "East Coast", "Namkhana Jetty & Sundarbans", true),
        IndiaLocationHub("siliguri", "Siliguri", "West Bengal", 26.7271, 88.3953, "North Bengal", "Hill Cart Road & NJP Junction", false),
        IndiaLocationHub("darjeeling", "Darjeeling", "West Bengal", 27.0410, 88.2663, "North Bengal", "Chowrasta Mall Road", false),
        IndiaLocationHub("durgapur", "Durgapur", "West Bengal", 23.5204, 87.3119, "East India", "City Centre & Benachity", false),
        IndiaLocationHub("asansol", "Asansol", "West Bengal", 23.6739, 86.9524, "East India", "GT Road & Burnpur", false),
        IndiaLocationHub("kharagpur", "Kharagpur", "West Bengal", 22.3460, 87.2320, "East India", "IIT Campus & Gol Bazaar", false),

        // Andhra Pradesh & Telangana
        IndiaLocationHub("visakhapatnam", "Visakhapatnam", "Andhra Pradesh", 17.6945, 83.2994, "East Coast", "RK Beach & Fishing Harbour", true),
        IndiaLocationHub("srikakulam", "Srikakulam", "Andhra Pradesh", 18.2949, 83.8938, "East Coast", "Kalingapatnam Coast & RTC Complex", true),
        IndiaLocationHub("kakinada", "Kakinada", "Andhra Pradesh", 16.9891, 82.2475, "East Coast", "Kakinada Port & Uppada Coast", true),
        IndiaLocationHub("rajahmundry", "Rajamahendravaram (Rajahmundry)", "Andhra Pradesh", 17.0005, 81.8040, "South-East India", "Godavari Bridge & Kotipalli", false),
        IndiaLocationHub("machilipatnam", "Machilipatnam", "Andhra Pradesh", 16.1875, 81.1389, "East Coast", "Manginapudi Beach Road", true),
        IndiaLocationHub("vijayawada", "Vijayawada", "Andhra Pradesh", 16.5062, 80.6480, "South-East India", "Prakasam Barrage & Benz Circle", false),
        IndiaLocationHub("guntur", "Guntur", "Andhra Pradesh", 16.3067, 80.4365, "South-East India", "Brodipet & Amaravati Road", false),
        IndiaLocationHub("ongole", "Ongole", "Andhra Pradesh", 15.5057, 80.0499, "East Coast", "Kothapatnam Coast & Trunk Road", true),
        IndiaLocationHub("nellore", "Nellore", "Andhra Pradesh", 14.4426, 79.9865, "East Coast", "Krishnapatnam Port & Gandhi Bomma", true),
        IndiaLocationHub("tirupati", "Tirupati", "Andhra Pradesh", 13.6288, 79.4192, "South India", "Alipiri & Tirumala Bypass", false),
        IndiaLocationHub("kurnool", "Kurnool", "Andhra Pradesh", 15.8281, 78.0373, "South India", "Konda Reddy Fort & NH-44", false),
        IndiaLocationHub("hyderabad", "Hyderabad", "Telangana", 17.3850, 78.4867, "South-Central India", "Hussain Sagar & Secunderabad", false),
        IndiaLocationHub("warangal", "Warangal", "Telangana", 17.9689, 79.5941, "South-Central India", "Hanamkonda & Kazipet", false),
        IndiaLocationHub("nizamabad", "Nizamabad", "Telangana", 18.6725, 78.0941, "South-Central India", "Station Road & Collectorate", false),
        IndiaLocationHub("karimnagar", "Karimnagar", "Telangana", 18.4386, 79.1288, "South-Central India", "Tower Circle & Lower Manair", false),

        // Tamil Nadu & Puducherry
        IndiaLocationHub("chennai", "Chennai", "Tamil Nadu", 13.0827, 80.2707, "East Coast", "Marina Beach & Kasimedu Harbour", true),
        IndiaLocationHub("ennore", "Ennore / Tiruvottiyur", "Tamil Nadu", 13.2146, 80.3204, "East Coast", "Kamarajar Port & Ennore Creek", true),
        IndiaLocationHub("cuddalore", "Cuddalore", "Tamil Nadu", 11.7480, 79.7714, "East Coast", "Silver Beach & Cuddalore OT Port", true),
        IndiaLocationHub("nagapattinam", "Nagapattinam", "Tamil Nadu", 10.7672, 79.8449, "East Coast", "Velankanni Road & Fishing Jetty", true),
        IndiaLocationHub("thanjavur", "Thanjavur", "Tamil Nadu", 10.7870, 79.1378, "South India", "Brihadeeswarar & New Bus Stand", false),
        IndiaLocationHub("trichy", "Tiruchirappalli (Trichy)", "Tamil Nadu", 10.7905, 78.7047, "South India", "Central Bus Stand & Srirangam", false),
        IndiaLocationHub("rameswaram", "Rameswaram", "Tamil Nadu", 9.2876, 79.3129, "East Coast", "Pamban Bridge & Agni Theertham", true),
        IndiaLocationHub("thoothukudi", "Thoothukudi (Tuticorin)", "Tamil Nadu", 8.7642, 78.1348, "East Coast", "VO Chidambaranar Port", true),
        IndiaLocationHub("tirunelveli", "Tirunelveli", "Tamil Nadu", 8.7139, 77.7567, "South India", "Palayamkottai & Junction", false),
        IndiaLocationHub("nagercoil", "Nagercoil", "Tamil Nadu", 8.1833, 77.4119, "Southern Tip", "Vadasery & Kanyakumari Road", true),
        IndiaLocationHub("kanyakumari", "Kanyakumari", "Tamil Nadu", 8.0883, 77.5385, "Southern Tip", "Triveni Sangam & Lighthouse", true),
        IndiaLocationHub("madurai", "Madurai", "Tamil Nadu", 9.9252, 78.1198, "South India", "Meenakshi Temple & Periyar Bus Stand", false),
        IndiaLocationHub("coimbatore", "Coimbatore", "Tamil Nadu", 11.0168, 76.9558, "South India", "Gandhipuram & Town Hall", false),
        IndiaLocationHub("salem", "Salem", "Tamil Nadu", 11.6643, 78.1460, "South India", "Five Roads & New Bus Stand", false),
        IndiaLocationHub("vellore", "Vellore", "Tamil Nadu", 12.9165, 79.1325, "South India", "CMC Hospital & Katpadi", false),
        IndiaLocationHub("puducherry", "Puducherry", "Puducherry", 11.9416, 79.8083, "East Coast", "Promenade Beach & Harbour Road", true),
        IndiaLocationHub("karaikal", "Karaikal", "Puducherry", 10.9254, 79.8380, "East Coast", "Karaikal Port & Beach Road", true),

        // Kerala
        IndiaLocationHub("thiruvananthapuram", "Thiruvananthapuram", "Kerala", 8.5241, 76.9366, "West Coast", "Vizhinjam Harbour & Central Station", true),
        IndiaLocationHub("kollam", "Kollam", "Kerala", 8.8932, 76.6141, "West Coast", "Neendakara Harbour & Chinnakada", true),
        IndiaLocationHub("alappuzha", "Alappuzha", "Kerala", 9.4981, 76.3388, "West Coast", "Alappuzha Beach & Boat Jetty", true),
        IndiaLocationHub("kochi", "Kochi", "Kerala", 9.9312, 76.2673, "West Coast", "Fort Kochi & Vypeen Jetty", true),
        IndiaLocationHub("thrissur", "Thrissur", "Kerala", 10.5276, 76.2144, "South India", "Swaraj Round & Sakthan Stand", false),
        IndiaLocationHub("kozhikode", "Kozhikode (Calicut)", "Kerala", 11.2588, 75.7804, "West Coast", "Beypore Port & Beach Road", true),
        IndiaLocationHub("kannur", "Kannur", "Kerala", 11.8745, 75.3704, "West Coast", "Azhikkal Port & Payyambalam", true),
        IndiaLocationHub("kasaragod", "Kasaragod", "Kerala", 12.4996, 74.9869, "West Coast", "Bekal Coast & Kanhangad Road", true),

        // Karnataka & Goa
        IndiaLocationHub("bengaluru", "Bengaluru", "Karnataka", 12.9716, 77.5946, "South India", "Majestic & Vidhana Soudha", false),
        IndiaLocationHub("mysuru", "Mysuru", "Karnataka", 12.2958, 76.6394, "South India", "KR Circle & Palace Road", false),
        IndiaLocationHub("mangaluru", "Mangaluru", "Karnataka", 12.9141, 74.8560, "West Coast", "Old Port Bunder & Panambur", true),
        IndiaLocationHub("udupi", "Udupi / Malpe", "Karnataka", 13.3409, 74.7421, "West Coast", "Malpe Fishing Harbour", true),
        IndiaLocationHub("karwar", "Karwar", "Karnataka", 14.8136, 74.1297, "West Coast", "Rabindranath Tagore Beach & Baitkol Port", true),
        IndiaLocationHub("hubballi", "Hubballi-Dharwad", "Karnataka", 15.3647, 75.1240, "South India", "Channamma Circle & Railway Junction", false),
        IndiaLocationHub("belagavi", "Belagavi", "Karnataka", 15.8497, 74.4977, "South-West India", "Tilakwadi & Central Bus Stand", false),
        IndiaLocationHub("panaji", "Panaji", "Goa", 15.4909, 73.8278, "West Coast", "Mandovi Riverfront & Miramar", true),
        IndiaLocationHub("margao", "Margao", "Goa", 15.2832, 73.9862, "West Coast", "Colva Road & Konkan Railway Station", true),
        IndiaLocationHub("vasco_da_gama", "Vasco da Gama", "Goa", 15.3982, 73.8113, "West Coast", "Mormugao Port & Dabolim", true),

        // Maharashtra (distinctly listing suburbs/nearby cities so none collapse into Colaba!)
        IndiaLocationHub("mumbai", "Mumbai", "Maharashtra", 19.0760, 72.8777, "West Coast", "Dadar, Bandra & Central Mumbai", true),
        IndiaLocationHub("colaba", "Colaba (South Mumbai)", "Maharashtra", 18.9067, 72.8147, "West Coast", "Sassoon Dock & Gateway of India", true),
        IndiaLocationHub("andheri", "Andheri (Mumbai West)", "Maharashtra", 19.1136, 72.8697, "West Coast", "Andheri Station & Versova Jetty", true),
        IndiaLocationHub("borivali", "Borivali (Mumbai North)", "Maharashtra", 19.2307, 72.8567, "West Coast", "Gorai Jetty & Western Express Hwy", true),
        IndiaLocationHub("thane", "Thane", "Maharashtra", 19.2183, 72.9781, "West India", "Thane Station & Ghodbunder Road", false),
        IndiaLocationHub("navi_mumbai", "Navi Mumbai (Vashi)", "Maharashtra", 19.0330, 73.0297, "West Coast", "Vashi Sector 17 & Palm Beach Road", true),
        IndiaLocationHub("panvel", "Panvel", "Maharashtra", 18.9894, 73.1175, "West India", "Panvel Junction & Old Mumbai-Pune Hwy", false),
        IndiaLocationHub("kalyan", "Kalyan-Dombivli", "Maharashtra", 19.2403, 73.1305, "West India", "Kalyan Junction & Agra Road", false),
        IndiaLocationHub("vasai_virar", "Vasai-Virar", "Maharashtra", 19.3919, 72.8397, "West Coast", "Arnala Beach & Vasai Fort Road", true),
        IndiaLocationHub("alibaug", "Alibaug", "Maharashtra", 18.6414, 72.8722, "West Coast", "Mandwa Jetty & Alibaug Beach", true),
        IndiaLocationHub("ratnagiri", "Ratnagiri", "Maharashtra", 16.9902, 73.3120, "West Coast", "Mirkarwada Fishing Port", true),
        IndiaLocationHub("malvan", "Malvan / Sindhudurg", "Maharashtra", 16.0604, 73.4653, "West Coast", "Malvan Jetty & Tarkarli Road", true),
        IndiaLocationHub("pune", "Pune", "Maharashtra", 18.5204, 73.8567, "West India", "Shivajinagar & Swargate", false),
        IndiaLocationHub("nashik", "Nashik", "Maharashtra", 19.9975, 73.7898, "West India", "Panchavati & Mumbai Naka", false),
        IndiaLocationHub("aurangabad", "Chhatrapati Sambhajinagar (Aurangabad)", "Maharashtra", 19.8762, 75.3433, "West India", "Kranti Chowk & Station Road", false),
        IndiaLocationHub("nagpur", "Nagpur", "Maharashtra", 21.1458, 79.0882, "Central India", "Zero Mile & Sitabuldi", false),
        IndiaLocationHub("kolhapur", "Kolhapur", "Maharashtra", 16.7050, 74.2433, "West India", "Mahalaxmi Mandir & Rankala", false),
        IndiaLocationHub("solapur", "Solapur", "Maharashtra", 17.6599, 75.9064, "West India", "Siddheshwar & Railway Station", false),

        // Gujarat & Daman/Diu
        IndiaLocationHub("ahmedabad", "Ahmedabad", "Gujarat", 23.0225, 72.5714, "West India", "Sabarmati Riverfront & Kalupur", false),
        IndiaLocationHub("surat", "Surat", "Gujarat", 21.1702, 72.8311, "West Coast", "Hazira Port & Dumas Road", true),
        IndiaLocationHub("vadodara", "Vadodara", "Gujarat", 22.3072, 73.1812, "West India", "Alkapuri & Sayajigunj", false),
        IndiaLocationHub("rajkot", "Rajkot", "Gujarat", 22.3039, 70.8022, "West India", "Race Course Ring Road", false),
        IndiaLocationHub("bhavnagar", "Bhavnagar", "Gujarat", 21.7645, 72.1519, "West Coast", "Ghogha Ro-Ro Ferry & Port", true),
        IndiaLocationHub("veraval", "Veraval", "Gujarat", 20.9077, 70.3679, "West Coast", "Veraval Fishing Harbour & Somnath", true),
        IndiaLocationHub("porbandar", "Porbandar", "Gujarat", 21.6417, 69.6293, "West Coast", "Porbandar Harbour & Chowpatty", true),
        IndiaLocationHub("jamnagar", "Jamnagar", "Gujarat", 22.4707, 70.0577, "West Coast", "Bedi Port & Lakhota Lake", true),
        IndiaLocationHub("dwarka", "Dwarka", "Gujarat", 22.2442, 68.9685, "West Coast", "Okha Jetty & Gomti Ghat", true),
        IndiaLocationHub("mandvi", "Mandvi (Kutch)", "Gujarat", 22.8328, 69.3524, "West Coast", "Mandvi Port & Wind Farm Beach", true),
        IndiaLocationHub("kandla", "Gandhidham / Kandla", "Gujarat", 23.0753, 70.1337, "West Coast", "Deendayal Port Trust", true),
        IndiaLocationHub("bhuj", "Bhuj", "Gujarat", 23.2420, 69.6669, "West India", "Hamirsar Lake & Jubilee Ground", false),
        IndiaLocationHub("daman", "Daman", "Dadra & Nagar Haveli and Daman & Diu", 20.3974, 72.8328, "West Coast", "Moti Daman Jetty & Devka Beach", true),
        IndiaLocationHub("diu", "Diu", "Dadra & Nagar Haveli and Daman & Diu", 20.7144, 70.9874, "West Coast", "Diu Fort & Vanakbara Harbour", true),

        // North & Central India
        IndiaLocationHub("new_delhi", "New Delhi", "Delhi", 28.6139, 77.2090, "North India", "Connaught Place & India Gate", false),
        IndiaLocationHub("noida", "Noida", "Uttar Pradesh", 28.5355, 77.3910, "North India", "Sector 18 & Botanical Garden", false),
        IndiaLocationHub("gurugram", "Gurugram", "Haryana", 28.4595, 77.0266, "North India", "CyberHub & IFFCO Chowk", false),
        IndiaLocationHub("faridabad", "Faridabad", "Haryana", 28.4089, 77.3178, "North India", "Bata Chowk & Badkhal", false),
        IndiaLocationHub("ghaziabad", "Ghaziabad", "Uttar Pradesh", 28.6692, 77.4538, "North India", "Vaishali & Old Bus Adda", false),
        IndiaLocationHub("jaipur", "Jaipur", "Rajasthan", 26.9124, 75.7873, "North-West India", "MI Road & Sindhi Camp", false),
        IndiaLocationHub("jodhpur", "Jodhpur", "Rajasthan", 26.2389, 73.0243, "North-West India", "Clock Tower & Paota", false),
        IndiaLocationHub("udaipur", "Udaipur", "Rajasthan", 24.5854, 73.7125, "North-West India", "Fateh Sagar & Surajpole", false),
        IndiaLocationHub("kota", "Kota", "Rajasthan", 25.2138, 75.8648, "North-West India", "Chambal Garden & Talwandi", false),
        IndiaLocationHub("bikaner", "Bikaner", "Rajasthan", 28.0229, 73.3119, "North-West India", "Junagarh & Station Road", false),
        IndiaLocationHub("ajmer", "Ajmer", "Rajasthan", 26.4499, 74.6399, "North-West India", "Ana Sagar & Railway Junction", false),
        IndiaLocationHub("lucknow", "Lucknow", "Uttar Pradesh", 26.8467, 80.9462, "North India", "Hazratganj & Charbagh", false),
        IndiaLocationHub("kanpur", "Kanpur", "Uttar Pradesh", 26.4499, 80.3319, "North India", "Kanpur Central & Civil Lines", false),
        IndiaLocationHub("agra", "Agra", "Uttar Pradesh", 27.1767, 78.0081, "North India", "Agra Cantt & MG Road", false),
        IndiaLocationHub("varanasi", "Varanasi", "Uttar Pradesh", 25.3176, 82.9739, "North India", "Dashashwamedh Ghat & Cantt", false),
        IndiaLocationHub("prayagraj", "Prayagraj", "Uttar Pradesh", 25.4358, 81.8463, "North India", "Sangam & Civil Lines", false),
        IndiaLocationHub("gorakhpur", "Gorakhpur", "Uttar Pradesh", 26.7606, 83.3732, "North India", "Golghar & Railway Junction", false),
        IndiaLocationHub("meerut", "Meerut", "Uttar Pradesh", 28.9845, 77.7064, "North India", "Begum Bridge & Cantt", false),
        IndiaLocationHub("bareilly", "Bareilly", "Uttar Pradesh", 28.3670, 79.4304, "North India", "Civil Lines & Butler Plaza", false),
        IndiaLocationHub("patna", "Patna", "Bihar", 25.5941, 85.1376, "East India", "Gandhi Maidan & Patna Junction", false),
        IndiaLocationHub("gaya", "Gaya", "Bihar", 24.7914, 85.0002, "East India", "Gandhi Maidan & Bodhgaya Road", false),
        IndiaLocationHub("muzaffarpur", "Muzaffarpur", "Bihar", 26.1197, 85.3910, "East India", "Motijheel & Station Road", false),
        IndiaLocationHub("bhagalpur", "Bhagalpur", "Bihar", 25.2425, 86.9842, "East India", "Tilkamanjhi & Station Chowk", false),
        IndiaLocationHub("ranchi", "Ranchi", "Jharkhand", 23.3441, 85.3096, "East India", "Albert Ekka Chowk & Hatia", false),
        IndiaLocationHub("jamshedpur", "Jamshedpur", "Jharkhand", 22.8046, 86.2029, "East India", "Bistupur & Sakchi", false),
        IndiaLocationHub("dhanbad", "Dhanbad", "Jharkhand", 23.7957, 86.4304, "East India", "Bank More & Station Road", false),
        IndiaLocationHub("raipur", "Raipur", "Chhattisgarh", 21.2514, 81.6296, "Central India", "Ghadi Chowk & Telibandha", false),
        IndiaLocationHub("bilaspur", "Bilaspur", "Chhattisgarh", 22.0797, 82.1409, "Central India", "Nehru Chowk & Tarbahar", false),
        IndiaLocationHub("bhopal", "Bhopal", "Madhya Pradesh", 23.2599, 77.4126, "Central India", "Upper Lake & Habibganj", false),
        IndiaLocationHub("indore", "Indore", "Madhya Pradesh", 22.7196, 75.8577, "Central India", "Rajwada & Vijay Nagar", false),
        IndiaLocationHub("jabalpur", "Jabalpur", "Madhya Pradesh", 23.1815, 79.9864, "Central India", "Civic Centre & Sadar", false),
        IndiaLocationHub("gwalior", "Gwalior", "Madhya Pradesh", 26.2183, 78.1828, "Central India", "Phool Bagh & Lashkar", false),
        IndiaLocationHub("ujjain", "Ujjain", "Madhya Pradesh", 23.1765, 75.7885, "Central India", "Freeganj & Mahakal Corridor", false),

        // Himalayan, Punjab, Haryana, J&K, Ladakh
        IndiaLocationHub("chandigarh", "Chandigarh", "Chandigarh", 30.7333, 76.7794, "North India", "Sector 17 Plaza & Sukhna Lake", false),
        IndiaLocationHub("amritsar", "Amritsar", "Punjab", 31.6340, 74.8723, "North India", "Hall Gate & Golden Temple Road", false),
        IndiaLocationHub("ludhiana", "Ludhiana", "Punjab", 30.9010, 75.8573, "North India", "Clock Tower & Ferozepur Road", false),
        IndiaLocationHub("jalandhar", "Jalandhar", "Punjab", 31.3260, 75.5762, "North India", "Model Town & BMC Chowk", false),
        IndiaLocationHub("dehradun", "Dehradun", "Uttarakhand", 30.3165, 78.0322, "Himalayan North", "Clock Tower & ISBT", false),
        IndiaLocationHub("haridwar", "Haridwar", "Uttarakhand", 29.9457, 78.1642, "Himalayan North", "Har Ki Pauri & Ranipur More", false),
        IndiaLocationHub("nainital", "Nainital", "Uttarakhand", 29.3919, 79.4542, "Himalayan North", "Mallital & Naini Lake", false),
        IndiaLocationHub("shimla", "Shimla", "Himachal Pradesh", 31.1048, 77.1734, "Himalayan North", "The Ridge & ISBT Tutikandi", false),
        IndiaLocationHub("dharamshala", "Dharamshala", "Himachal Pradesh", 32.2190, 76.3234, "Himalayan North", "Kotwali Bazaar & McLeod Ganj", false),
        IndiaLocationHub("jammu", "Jammu", "Jammu & Kashmir", 32.7266, 74.8570, "North India", "Tawi Bridge & Jewel Chowk", false),
        IndiaLocationHub("srinagar", "Srinagar", "Jammu & Kashmir", 34.0837, 74.7973, "North India", "Dal Lake Boulevard & Lal Chowk", false),
        IndiaLocationHub("leh", "Leh", "Ladakh", 34.1526, 77.5771, "Himalayan North", "Leh Main Market & Airport Road", false),

        // Northeast India
        IndiaLocationHub("guwahati", "Guwahati", "Assam", 26.1445, 91.7362, "Northeast India", "Paltan Bazar & Brahmaputra Ghat", false),
        IndiaLocationHub("dibrugarh", "Dibrugarh", "Assam", 27.4728, 94.9120, "Northeast India", "Chowkidinghee & Brahmaputra Dyke", false),
        IndiaLocationHub("silchar", "Silchar", "Assam", 24.8333, 92.7789, "Northeast India", "Club Road & Rangirkhari", false),
        IndiaLocationHub("shillong", "Shillong", "Meghalaya", 25.5788, 91.8933, "Northeast India", "Police Bazar & Ward's Lake", false),
        IndiaLocationHub("imphal", "Imphal", "Manipur", 24.8170, 93.9368, "Northeast India", "Ima Keithel & Kangla Gate", false),
        IndiaLocationHub("agartala", "Agartala", "Tripura", 23.8315, 91.2868, "Northeast India", "Ujjayanta Palace & Battala", false),
        IndiaLocationHub("aizawl", "Aizawl", "Mizoram", 23.7271, 92.7176, "Northeast India", "Bara Bazar & Dawrpui", false),
        IndiaLocationHub("kohima", "Kohima", "Nagaland", 25.6751, 94.1086, "Northeast India", "BOC & Razhu Point", false),
        IndiaLocationHub("itanagar", "Itanagar", "Arunachal Pradesh", 27.0844, 93.6053, "Northeast India", "Ganga Market & Naharlagun", false),
        IndiaLocationHub("gangtok", "Gangtok", "Sikkim", 27.3314, 88.6138, "Northeast India", "MG Marg & Deorali", false),

        // Island Territories
        IndiaLocationHub("port_blair", "Sri Vijaya Puram (Port Blair)", "Andaman & Nicobar", 11.6234, 92.7265, "Bay of Bengal Islands", "Aberdeen Bazaar & Phoenix Bay Jetty", true),
        IndiaLocationHub("car_nicobar", "Car Nicobar", "Andaman & Nicobar", 9.1567, 92.7834, "Bay of Bengal Islands", "Malacca Jetty & HQ Road", true),
        IndiaLocationHub("kavaratti", "Kavaratti", "Lakshadweep", 10.5669, 72.6417, "Arabian Sea Islands", "Kavaratti Jetty & Lagoon Secretariat", true),
        IndiaLocationHub("agatti", "Agatti Island", "Lakshadweep", 10.8565, 72.1942, "Arabian Sea Islands", "Agatti Jetty & Aerodrome", true),
    )

    // Simplified India coastline & islands outline polygons for 100% offline vector map rendering (< 10 KB)
    val indiaMainlandOutline: List<GeoPoint> = listOf(
        GeoPoint(35.5, 76.8), GeoPoint(34.2, 74.0), GeoPoint(32.5, 74.5), GeoPoint(30.0, 73.8),
        GeoPoint(27.0, 70.0), GeoPoint(24.0, 68.5), GeoPoint(23.2, 68.6), GeoPoint(22.3, 69.0),
        GeoPoint(20.9, 70.3), GeoPoint(20.7, 72.1), GeoPoint(21.6, 72.6), GeoPoint(19.1, 72.8),
        GeoPoint(16.9, 73.3), GeoPoint(15.4, 73.8), GeoPoint(12.9, 74.8), GeoPoint(9.9, 76.2),
        GeoPoint(8.1, 77.5), GeoPoint(9.3, 79.3), GeoPoint(10.8, 79.8), GeoPoint(13.1, 80.3),
        GeoPoint(16.2, 81.2), GeoPoint(17.7, 83.3), GeoPoint(19.8, 85.8), GeoPoint(20.3, 86.7),
        GeoPoint(21.6, 87.5), GeoPoint(21.7, 88.9), GeoPoint(24.5, 88.5), GeoPoint(26.5, 89.8),
        GeoPoint(27.8, 95.8), GeoPoint(25.2, 94.6), GeoPoint(23.5, 92.8), GeoPoint(23.8, 91.2),
        GeoPoint(26.2, 88.2), GeoPoint(27.5, 85.0), GeoPoint(28.5, 81.0), GeoPoint(30.8, 78.8),
        GeoPoint(32.8, 78.6), GeoPoint(35.5, 76.8),
    )

    val andamanOutline: List<GeoPoint> = listOf(
        GeoPoint(13.5, 92.9), GeoPoint(12.6, 92.8), GeoPoint(11.6, 92.7),
        GeoPoint(10.7, 92.5), GeoPoint(9.2, 92.8), GeoPoint(7.0, 93.8),
    )

    // Major offline highway / coastal corridor links for whole-India route visualization
    val majorIndiaCorridors: List<Pair<String, String>> = listOf(
        "new_delhi" to "jaipur",
        "jaipur" to "jodhpur",
        "jaipur" to "udaipur",
        "udaipur" to "ahmedabad",
        "ahmedabad" to "vadodara",
        "vadodara" to "surat",
        "surat" to "daman",
        "daman" to "vasai_virar",
        "vasai_virar" to "mumbai",
        "mumbai" to "thane",
        "mumbai" to "navi_mumbai",
        "navi_mumbai" to "pune",
        "pune" to "kolhapur",
        "mumbai" to "alibaug",
        "alibaug" to "ratnagiri",
        "ratnagiri" to "panaji",
        "panaji" to "karwar",
        "karwar" to "udupi",
        "udupi" to "mangaluru",
        "mangaluru" to "kannur",
        "kannur" to "kozhikode",
        "kozhikode" to "thrissur",
        "thrissur" to "kochi",
        "kochi" to "alappuzha",
        "alappuzha" to "kollam",
        "kollam" to "thiruvananthapuram",
        "thiruvananthapuram" to "nagercoil",
        "nagercoil" to "kanyakumari",
        "kanyakumari" to "thoothukudi",
        "thoothukudi" to "rameswaram",
        "rameswaram" to "nagapattinam",
        "nagapattinam" to "karaikal",
        "karaikal" to "cuddalore",
        "cuddalore" to "puducherry",
        "puducherry" to "chennai",
        "chennai" to "nellore",
        "nellore" to "ongole",
        "ongole" to "vijayawada",
        "vijayawada" to "machilipatnam",
        "machilipatnam" to "kakinada",
        "kakinada" to "visakhapatnam",
        "visakhapatnam" to "srikakulam",
        "srikakulam" to "gopalpur",
        "gopalpur" to "puri",
        "puri" to "bhubaneswar",
        "bhubaneswar" to "cuttack",
        "cuttack" to "paradip",
        "cuttack" to "bhadrak",
        "bhadrak" to "balasore",
        "balasore" to "digha",
        "digha" to "haldia",
        "haldia" to "kolkata",
        "kolkata" to "sagar_island",
        "new_delhi" to "chandigarh",
        "chandigarh" to "ludhiana",
        "ludhiana" to "amritsar",
        "chandigarh" to "shimla",
        "chandigarh" to "jammu",
        "jammu" to "srinagar",
        "srinagar" to "leh",
        "new_delhi" to "dehradun",
        "new_delhi" to "agra",
        "new_delhi" to "lucknow",
        "lucknow" to "kanpur",
        "lucknow" to "gorakhpur",
        "lucknow" to "varanasi",
        "varanasi" to "prayagraj",
        "varanasi" to "patna",
        "patna" to "ranchi",
        "ranchi" to "jamshedpur",
        "jamshedpur" to "kharagpur",
        "kharagpur" to "kolkata",
        "kolkata" to "siliguri",
        "siliguri" to "gangtok",
        "siliguri" to "guwahati",
        "guwahati" to "dibrugarh",
        "guwahati" to "shillong",
        "guwahati" to "imphal",
        "guwahati" to "agartala",
        "new_delhi" to "bhopal",
        "bhopal" to "indore",
        "bhopal" to "nagpur",
        "nagpur" to "raipur",
        "raipur" to "sambalpur",
        "sambalpur" to "cuttack",
        "nagpur" to "hyderabad",
        "hyderabad" to "warangal",
        "hyderabad" to "vijayawada",
        "hyderabad" to "bengaluru",
        "bengaluru" to "mysuru",
        "bengaluru" to "chennai",
        "bengaluru" to "salem",
        "salem" to "coimbatore",
        "coimbatore" to "madurai",
        "madurai" to "tirunelveli",
        "tirunelveli" to "kanyakumari",
        "pune" to "nashik",
        "pune" to "hyderabad",
        "ahmedabad" to "rajkot",
        "rajkot" to "jamnagar",
        "jamnagar" to "dwarka",
        "rajkot" to "veraval",
        "veraval" to "porbandar",
        "ahmedabad" to "kandla",
        "kandla" to "bhuj",
    )

    fun searchLocations(query: String): List<IndiaLocationHub> {
        val raw = query.trim().lowercase(Locale.US)
        if (raw.isBlank()) return allIndiaHubs.take(18)
        val tokens = raw.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return allIndiaHubs.take(18)

        return allIndiaHubs
            .mapNotNull { hub ->
                val nameL = hub.name.lowercase(Locale.US)
                val stateL = hub.state.lowercase(Locale.US)
                val combined = "$nameL $stateL ${hub.nearbyLandmark.lowercase(Locale.US)} ${hub.regionTag.lowercase(Locale.US)}"
                val allMatch = tokens.all { tok -> combined.contains(tok) }
                if (!allMatch) return@mapNotNull null

                val score = when {
                    nameL == raw -> 0
                    nameL.startsWith(raw) -> 1
                    tokens.all { nameL.contains(it) } -> 2
                    stateL.startsWith(raw) -> 3
                    else -> 4
                }
                score to hub
            }
            .sortedWith(compareBy<Pair<Int, IndiaLocationHub>> { it.first }.thenBy { it.second.name })
            .map { it.second }
    }

    fun searchLocationsWithLandmark(
        areaQuery: String,
        landmarkOrStreet: String,
    ): List<IndiaLocationHub> {
        val cleanArea = areaQuery.trim()
        val cleanStreet = landmarkOrStreet.trim()
        if (cleanStreet.isBlank()) {
            return searchLocations(cleanArea)
        }

        val combined = listOf(cleanStreet, cleanArea).filter { it.isNotBlank() }.joinToString(" ")
        val directMatches = searchLocations(combined)
        val areaMatches = when {
            cleanArea.isNotBlank() -> searchLocations(cleanArea)
            else -> {
                val streetTokens = cleanStreet.lowercase(Locale.US)
                    .split(Regex("[,\\s]+"))
                    .filter { it.length >= 3 }
                streetTokens.flatMap { tok -> searchLocations(tok) }.distinctBy { it.id }
            }
        }

        val syntheticStreetMatches = areaMatches.take(5).map { hub ->
            val slug = cleanStreet.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").take(24)
            hub.copy(
                id = "street_${slug}_${hub.id}",
                name = "$cleanStreet, ${hub.name}",
                regionTag = "Street / Landmark",
                nearbyLandmark = "$cleanStreet • Near ${hub.nearbyLandmark}",
            )
        }

        return (directMatches + syntheticStreetMatches + areaMatches)
            .distinctBy { it.id }
    }

    fun nearestHub(lat: Double, lon: Double): IndiaLocationHub =
        allIndiaHubs.minByOrNull { GeoMath.distanceKm(lat, lon, it.lat, it.lon) } ?: allIndiaHubs.first()

    /**
     * Generates deterministic, offline-available emergency shelters, hospitals, schools,
     * and university relief campuses with full addresses and nearby landmarks centered
     * EXACTLY at (centerLat, centerLon) anywhere in India (never snapping back to another hub).
     */
    fun generateOfflineFacilitiesAround(
        centerLat: Double,
        centerLon: Double,
        userLat: Double,
        userLon: Double,
        placeNameOverride: String? = null,
        stateNameOverride: String? = null,
    ): List<ShelterPoint> {
        val nearest = nearestHub(centerLat, centerLon)
        val hubDist = GeoMath.distanceKm(centerLat, centerLon, nearest.lat, nearest.lon)

        val cleanOverride = placeNameOverride?.trim()?.takeIf { it.isNotBlank() }
        val resolvedName = when {
            cleanOverride != null -> cleanOverride.substringBefore(",").trim()
            hubDist <= 12.0 -> nearest.name
            else -> "${nearest.name} Sector"
        }
        val resolvedState = stateNameOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: cleanOverride?.substringAfter(",", "")?.trim()?.takeIf { it.isNotBlank() }
            ?: nearest.state

        val placeLabel = "$resolvedName, $resolvedState (${"%.3f".format(Locale.US, centerLat)}°N, ${"%.3f".format(Locale.US, centerLon)}°E)"
        val landmark = if (cleanOverride != null) {
            "Near $resolvedName Main Square & Highway Corridor"
        } else if (hubDist <= 12.0) {
            nearest.nearbyLandmark
        } else {
            "Main Junction & Relief Access Road"
        }

        val slug = resolvedName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "india" }
        val coordSlug = "${slug}_${(centerLat * 100).roundToInt()}_${(centerLon * 100).roundToInt()}"

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isDayOpen = currentHour in 7..19

        val generated = listOf(
            ShelterPoint(
                id = "offline_shelter_$coordSlug",
                name = "$resolvedName Multipurpose Disaster & Safe Shelter",
                category = FacilityCategory.CYCLONE_SHELTER,
                lat = centerLat + 0.0085,
                lon = centerLon + 0.0072,
                address = "Relief Block 1, $placeLabel",
                nearbyLandmark = "$landmark (250m East)",
                openHoursLabel = "24/7 Emergency Open",
                isOpenNow = true,
                capacity = 1400,
                phone = "1070",
                isFromOverpass = false,
            ),
            ShelterPoint(
                id = "offline_hospital_$coordSlug",
                name = "$resolvedName District Government & Trauma Hospital",
                category = FacilityCategory.HOSPITAL,
                lat = centerLat - 0.0068,
                lon = centerLon + 0.0094,
                address = "Hospital Main Road, $placeLabel",
                nearbyLandmark = "Opposite Red Cross Blood Bank & Bus Stand ($resolvedName)",
                openHoursLabel = "24 Hours Trauma & ER",
                isOpenNow = true,
                capacity = 520,
                phone = "108",
                isFromOverpass = false,
            ),
            ShelterPoint(
                id = "offline_school_$coordSlug",
                name = "$resolvedName Government High School Relief Wing",
                category = FacilityCategory.SCHOOL,
                lat = centerLat + 0.0112,
                lon = centerLon - 0.0081,
                address = "Vidyalaya Marg, $placeLabel",
                nearbyLandmark = "Adjacent to Municipal Water Tank & Police Outpost",
                openHoursLabel = if (isDayOpen) "Open Now (07:00–19:00) • 24h Alert Mode" else "Emergency Shelter Standby (07:00–19:00)",
                isOpenNow = true,
                capacity = 750,
                phone = "112",
                isFromOverpass = false,
            ),
            ShelterPoint(
                id = "offline_univ_$coordSlug",
                name = "$resolvedName / $resolvedState Academic Relief Campus",
                category = FacilityCategory.UNIVERSITY,
                lat = centerLat - 0.0145,
                lon = centerLon - 0.0118,
                address = "Campus Road, $placeLabel",
                nearbyLandmark = "Near Main Auditorium Gate & Helipad Ground",
                openHoursLabel = "Open 07:00–21:00 • Emergency 24h",
                isOpenNow = true,
                capacity = 2100,
                phone = "1077",
                isFromOverpass = false,
            ),
        )

        return generated.map { s ->
            val dKm = GeoMath.distanceKm(userLat, userLon, s.lat, s.lon)
            s.copy(
                distanceKm = dKm,
                etaMinutes = max(2, ((dKm / 26.0) * 60.0).roundToInt()),
            )
        }
    }

    /**
     * Generates a smooth, road-style multi-waypoint route offline between two coordinates
     * so route maps always work at sea or in zero-signal zones.
     */
    fun buildOfflineRouteWaypoints(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
    ): List<GeoPoint> {
        val dLat = toLat - fromLat
        val dLon = toLon - fromLon
        val mid1 = GeoPoint(fromLat + dLat * 0.33 + dLon * 0.06, fromLon + dLon * 0.30 - dLat * 0.04)
        val mid2 = GeoPoint(fromLat + dLat * 0.68 - dLon * 0.04, fromLon + dLon * 0.72 + dLat * 0.05)
        return listOf(
            GeoPoint(fromLat, fromLon),
            mid1,
            mid2,
            GeoPoint(toLat, toLon),
        )
    }
}
