package com.airronscape.sailing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sea Chart reference data taken from the OSRS Wiki (Mooring point and Shipwreck salvaging pages).
 */
public final class SeaChartData
{
	private SeaChartData()
	{
	}

	public static final class Port
	{
		public final String name;
		public final int sailingLevel;
		public final int x;
		public final int y;

		public Port(String name, int sailingLevel, int x, int y)
		{
			this.name = name;
			this.sailingLevel = sailingLevel;
			this.x = x;
			this.y = y;
		}
	}

	public static final class WreckSpot
	{
		public final int tierIndex;
		public final int x;
		public final int y;

		public WreckSpot(int tierIndex, int x, int y)
		{
			this.tierIndex = tierIndex;
			this.x = x;
			this.y = y;
		}
	}

	public static final List<Port> PORTS;

	static
	{
		List<Port> p = new ArrayList<>();
		p.add(new Port("Port Sarim", 1, 3051, 3193));
		p.add(new Port("The Pandemonium", 1, 3070, 2987));
		p.add(new Port("Land's End", 5, 1507, 3403));
		p.add(new Port("Hosidius", 5, 1726, 3452));
		p.add(new Port("Musa Point", 10, 2961, 3146));
		p.add(new Port("Port Piscarilius", 15, 1845, 3687));
		p.add(new Port("Rimmington", 18, 2906, 3225));
		p.add(new Port("Catherby", 20, 2796, 3412));
		p.add(new Port("Brimhaven", 25, 2758, 3230));
		p.add(new Port("Ardougne", 28, 2671, 3265));
		p.add(new Port("Port Khazard", 30, 2686, 3162));
		p.add(new Port("Witchaven", 34, 2747, 3305));
		p.add(new Port("Entrana", 36, 2879, 3336));
		p.add(new Port("Civitas illa Fortis", 38, 1775, 3142));
		p.add(new Port("Corsair Cove", 40, 2580, 2844));
		p.add(new Port("Dognose Island", 40, 3061, 2631));
		p.add(new Port("Cairn Isle", 42, 2750, 2952));
		p.add(new Port("Chinchompa Island", 42, 1893, 3429));
		p.add(new Port("Sunset Coast", 44, 1512, 2974));
		p.add(new Port("Remote Island", 45, 2972, 2602));
		p.add(new Port("The Summer Shore", 45, 3174, 2367));
		p.add(new Port("The Little Pearl", 45, 3354, 2216));
		p.add(new Port("Aldarin", 46, 1452, 2970));
		p.add(new Port("Vatrachos Island", 46, 1872, 2984));
		p.add(new Port("The Onyx Crest", 47, 2997, 2288));
		p.add(new Port("Ruins of Unkah", 48, 3144, 2825));
		p.add(new Port("Shimmering Atoll", 49, 1557, 2770));
		p.add(new Port("Void Knights' Outpost", 50, 2651, 2678));
		p.add(new Port("Port Roberts", 50, 1861, 3307));
		p.add(new Port("Anglers' Retreat", 51, 2466, 2720));
		p.add(new Port("Red Rock", 52, 2809, 2509));
		p.add(new Port("Minotaurs' Rest", 54, 1958, 3116));
		p.add(new Port("Isle of Souls", 55, 2283, 2822));
		p.add(new Port("Isle of Bones", 56, 2533, 2530));
		p.add(new Port("Laguna Aurorae", 58, 1202, 2732));
		p.add(new Port("Charred Island", 60, 2660, 2394));
		p.add(new Port("Tear of the Soul", 61, 2318, 2773));
		p.add(new Port("Rellekka", 62, 2630, 3705));
		p.add(new Port("Wyrmscraig", 62, 2568, 2296));
		p.add(new Port("Wintumber Island", 63, 2057, 2605));
		p.add(new Port("The Crown Jewel", 64, 1765, 2658));
		p.add(new Port("Etceteria", 65, 2613, 3840));
		p.add(new Port("The Graveyard", 65, 2760, 3973));
		p.add(new Port("Port Tyras", 66, 2144, 3120));
		p.add(new Port("Lledrith Island", 66, 2097, 3187));
		p.add(new Port("Deepfin Point", 67, 1923, 2758));
		p.add(new Port("Jatizso", 68, 2412, 3780));
		p.add(new Port("Neitiznot", 68, 2309, 3782));
		p.add(new Port("Rainbow's End", 69, 2345, 2269));
		p.add(new Port("Prifddinas", 70, 2158, 3324));
		p.add(new Port("Sunbleak Island", 72, 2189, 2326));
		p.add(new Port("Ynysdail", 73, 2222, 3464));
		p.add(new Port("Waterbirth Island", 74, 2543, 3765));
		p.add(new Port("Piscatoris", 75, 2304, 3689));
		p.add(new Port("Lunar Isle", 76, 2152, 3881));
		p.add(new Port("Buccaneers' Haven", 76, 2080, 3690));
		p.add(new Port("Drumstick Isle", 79, 2150, 3529));
		p.add(new Port("Weiss", 80, 2861, 3971));
		p.add(new Port("Brittle Isle", 81, 1954, 4055));
		p.add(new Port("Grimstone", 87, 2928, 4055));
		PORTS = Collections.unmodifiableList(p);
	}

	public static final List<WreckSpot> WRECKS;

	static
	{
		List<WreckSpot> w = new ArrayList<>();
		add(w, 0, "1574,3326 1592,3303 1599,3299 1599,3313 1568,3330 1590,3339 1596,3334 1604,3318 3095,2928 3096,2934 3085,2955 3090,2959 3120,2989 3125,2984 3126,2957 3132,2951");
		add(w, 1, "1863,3832 1871,3828 1887,3830 1896,3827 1913,3836 1906,3844 2696,3050 2704,3050 2723,3027 2726,3066 2730,3034 2736,3066 2752,3324 2759,3318 2779,3324 2798,3308 2805,3311 2777,3333");
		add(w, 2, "2133,3291 2155,3280 2127,3386 2153,3375 2160,3346 2195,3450 2204,3445 2235,3474 2269,3460 2282,3467 2489,2694 2487,2813 2473,2836 2481,2839 2492,2822 2477,2964 2478,2993 2481,2953 2481,3001 2456,3017 2461,3008 2509,2833 2519,2832 2977,2890 2977,2899 2982,2918 2990,2924 3002,2934 3007,2925 3024,2878 3097,2759 3104,2753 3106,2776 3110,2768 3123,2814 3103,2841 3127,2823");
		add(w, 3, "1546,2636 1554,2643 1558,2675 1559,2662 1575,2655 1580,2665 1861,2546 1865,2556 1888,2554 1899,2549 1910,2530 1914,2543 2438,2172 2434,2162 2469,2149 2457,2146 2489,2168 2493,2154 2795,4028 2804,4024 2809,3996 2816,3987 2877,4044 2883,4030 3372,2112 3382,2119 3386,2161 3398,2152 3419,2132 3428,2124");
		add(w, 4, "1792,2869 1797,2878 1809,2828 1818,2836 1840,2825 1847,2817 2088,3656 2098,3654 2109,3669 2120,3664 2139,3662 2146,3668 2177,3804 2180,3815 2230,3834 2194,3840 2202,3845 2224,3840 2626,2539 2629,2547 2659,2556 2667,2558 2681,2538 2683,2548");
		add(w, 5, "1673,2384 1683,2381 1686,2428 1697,2422 1705,2402 1712,2394 1739,2232 1740,2195 1747,2189 1750,2237 1769,2210 1780,2211 2114,2217 2120,2226 2123,2192 2131,2189 2163,2192 2170,2200");
		add(w, 6, "1767,4090 1763,4111 1773,4148 1775,4099 1786,4151 1793,4149 2246,4115 2257,4114 2257,4147 2270,4143 2283,4107 2290,4116 2571,4152 2581,4147 2599,4097 2601,4130 2606,4106 2611,4125");
		add(w, 7, "1029,2957 1034,2966 1060,2967 1063,2975 1083,2949 1093,2952 1794,3995 1795,3984 1817,4022 1822,4011 1848,3970 1852,3979 1861,2163 1873,2168 1885,2117 1893,2124 1905,2140 1914,2145");
		WRECKS = Collections.unmodifiableList(w);
	}

	private static void add(List<WreckSpot> list, int tier, String coords)
	{
		for (String pair : coords.split(" "))
		{
			String[] xy = pair.split(",");
			list.add(new WreckSpot(tier, Integer.parseInt(xy[0]), Integer.parseInt(xy[1])));
		}
	}
}
