package com.example.model

import com.example.localization.AppLanguage

data class ChecklistTemplateItem(
    val key: String,
    val labelEn: String,
    val labelHi: String,
) {
    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HI) labelHi else labelEn
}

object ServiceCatalogDefaults {

    val defaultServices: List<ServiceItem> = listOf(
        ServiceItem(
            id = "ac_service",
            categoryKey = "ac",
            nameEn = "AC Installation, Repair & Maintenance",
            nameHi = "एसी इंस्टॉलेशन, रिपेयर और सर्विस",
            descriptionEn = "Split & Window AC installation, jet pump servicing, gas refilling, PCB repair, and cooling diagnostics.",
            descriptionHi = "स्प्लिट और विंडो एसी इंस्टॉलेशन, जेट पंप सर्विसिंग, गैस रिफिलिंग, पीसीबी रिपेयर और कूलिंग जांच।",
            basePrice = 499L,
            inspectionCharge = 149L,
            estimatedMinutes = 75L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "washing_machine",
            categoryKey = "washing_machine",
            nameEn = "Washing Machine Repair",
            nameHi = "वाशिंग मशीन रिपेयर",
            descriptionEn = "Front-load, top-load & semi-automatic repair for spin motor, drain pump, inlet valve, and drum noise.",
            descriptionHi = "फ्रंट-लोड, टॉप-लोड और सेमी-ऑटोमैटिक मशीन के मोटर, ड्रेन पंप, इनलेट वाल्व और ड्रम की मरम्मत।",
            basePrice = 349L,
            inspectionCharge = 149L,
            estimatedMinutes = 60L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "ro_purifier",
            categoryKey = "ro",
            nameEn = "RO Water Purifier Service",
            nameHi = "आरओ वाटर प्यूरीफायर सर्विस",
            descriptionEn = "Complete filter candle & RO membrane replacement, TDS calibration, booster pump check, and UV lamp repair.",
            descriptionHi = "फिल्टर कैंडल और आरओ मेम्ब्रेन बदलाव, टीडीएस जांच, बूस्टर पंप और यूवी लैंप की सर्विस।",
            basePrice = 399L,
            inspectionCharge = 99L,
            estimatedMinutes = 45L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "electrical_repair",
            categoryKey = "electrical",
            nameEn = "Electrical Repair & Installation",
            nameHi = "इलेक्ट्रिकल रिपेयर और इंस्टॉलेशन",
            descriptionEn = "MCB distribution board, wiring faults, switchboard replacement, earthing check, and appliance points.",
            descriptionHi = "एमसीबी बॉक्स, वायरिंग फॉल्ट, स्विचबोर्ड बदलाव, अर्थिंग जांच और नए पॉइंट इंस्टॉलेशन।",
            basePrice = 249L,
            inspectionCharge = 99L,
            estimatedMinutes = 45L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "fan_service",
            categoryKey = "fan",
            nameEn = "Fan Repair & Installation",
            nameHi = "पंखा रिपेयर और इंस्टॉलेशन",
            descriptionEn = "Ceiling, pedestal & exhaust fan mounting, capacitor replacement, winding/bearing noise fix, and regulator setup.",
            descriptionHi = "सीलिंग, स्टैंड व एग्जॉस्ट फैन इंस्टॉलेशन, कंडेनसर बदलाव, बेयरिंग आवाज सुधार और रेगुलेटर।",
            basePrice = 199L,
            inspectionCharge = 99L,
            estimatedMinutes = 35L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "geyser_service",
            categoryKey = "geyser",
            nameEn = "Geyser Repair & Installation",
            nameHi = "गीजर रिपेयर और इंस्टॉलेशन",
            descriptionEn = "Electric & gas geyser installation, heating element & thermostat replacement, pressure valve & leakage repair.",
            descriptionHi = "इलेक्ट्रिक और गैस गीजर इंस्टॉलेशन, हीटिंग कॉइल, थर्मोस्टेट बदलाव और लीकेज मरम्मत।",
            basePrice = 349L,
            inspectionCharge = 149L,
            estimatedMinutes = 55L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "iron_repair",
            categoryKey = "iron",
            nameEn = "Iron Repair",
            nameHi = "इस्त्री (आयरन) रिपेयर",
            descriptionEn = "Dry & steam iron thermostat calibration, heating element replacement, power cord & soleplate servicing.",
            descriptionHi = "ड्राई और स्टीम आयरन थर्मोस्टेट सेटिंग, कॉइल बदलाव, पावर केबल और सोलप्लेट सर्विस।",
            basePrice = 149L,
            inspectionCharge = 49L,
            estimatedMinutes = 30L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "plumbing_service",
            categoryKey = "plumbing",
            nameEn = "Plumbing Services",
            nameHi = "प्लंबिंग और नल मरम्मत सेवाएं",
            descriptionEn = "Tap & mixer repair, concealed pipe leakage, overhead tank & motor fitting, bathroom drainage clearing.",
            descriptionHi = "नल व मिक्सर मरम्मत, पाइप लीकेज, पानी टंकी व मोटर फिटिंग और बाथरूम ड्रेनेज सफाई।",
            basePrice = 249L,
            inspectionCharge = 99L,
            estimatedMinutes = 50L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "cctv_service",
            categoryKey = "cctv",
            nameEn = "CCTV Installation & Maintenance",
            nameHi = "सीसीटीवी कैमरा इंस्टॉलेशन और सर्विस",
            descriptionEn = "HD/IP camera installation, DVR/NVR configuration, mobile live-view setup, BNC/power supply troubleshooting.",
            descriptionHi = "एचडी/आईपी कैमरा फिटिंग, डीवीआर/एनवीआर सेटअप, मोबाइल लाइव व्यू और केबल/पावर सुधार।",
            basePrice = 599L,
            inspectionCharge = 199L,
            estimatedMinutes = 90L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "inverter_battery",
            categoryKey = "inverter",
            nameEn = "Inverter & Battery Services",
            nameHi = "इन्व्हर्टर और बैटरी सेवाएं",
            descriptionEn = "Home UPS/inverter installation, distilled water top-up, terminal cleaning, backup load & charging check.",
            descriptionHi = "होम इन्व्हर्टर फिटिंग, बैटरी डिस्टिल्ड वाटर टॉप-अप, टर्मिनल सफाई और चार्जिंग बैकअप जांच।",
            basePrice = 349L,
            inspectionCharge = 149L,
            estimatedMinutes = 50L,
            available = true,
            demoRecord = false,
        ),
        ServiceItem(
            id = "other_appliances",
            categoryKey = "other",
            nameEn = "Other Home Appliances",
            nameHi = "अन्य घरेलू उपकरण सेवाएं",
            descriptionEn = "Refrigerator, microwave oven, mixer grinder, air cooler, and stabilizer repair at your doorstep in Nawada.",
            descriptionHi = "फ्रिज, माइक्रोवेव, मिक्सर ग्राइंडर, कूलर और स्टेबलाइजर की नवादा में डोरस्टेप रिपेयर।",
            basePrice = 299L,
            inspectionCharge = 99L,
            estimatedMinutes = 60L,
            available = true,
            demoRecord = false,
        ),
    )

    fun checklistForService(serviceId: String, serviceName: String = ""): List<ChecklistTemplateItem> {
        val key = (serviceId + "_" + serviceName).lowercase()
        return when {
            key.contains("ac") -> listOf(
                ChecklistTemplateItem("ac_power", "Voltage & stabilizer check", "वोल्टेज और स्टेबलाइजर जांच"),
                ChecklistTemplateItem("ac_filter", "Indoor filter & coil cleaned", "इनडोर फिल्टर और कॉइल सफाई"),
                ChecklistTemplateItem("ac_drain", "Drain pipe blockage cleared", "ड्रेन पाइप ब्लॉकेज सफाई"),
                ChecklistTemplateItem("ac_gas", "Refrigerant gas pressure tested", "गैस प्रेशर और लीकेज जांच"),
                ChecklistTemplateItem("ac_cooling", "Grill temperature & airflow verified", "ग्रिल कूलिंग तापमान जांच"),
                ChecklistTemplateItem("ac_amp", "Compressor ampere draw tested", "कंप्रेसर एम्पियर लोड जांच"),
            )
            key.contains("washing") -> listOf(
                ChecklistTemplateItem("wm_inlet", "Water inlet valve & filter cleaned", "वाटर इनलेट वाल्व और फिल्टर सफाई"),
                ChecklistTemplateItem("wm_drain", "Drain pump & pipe checked", "ड्रेन पंप और पाइप जांच"),
                ChecklistTemplateItem("wm_belt", "Motor belt & clutch inspected", "मोटर बेल्ट और क्लच जांच"),
                ChecklistTemplateItem("wm_spin", "Spin & vibration balance tested", "स्पिन स्पीड और वाइब्रेशन जांच"),
                ChecklistTemplateItem("wm_earth", "Body earthing & safety check", "बॉडी अर्थिंग और सुरक्षा जांच"),
            )
            key.contains("ro") -> listOf(
                ChecklistTemplateItem("ro_tds_in", "Raw water TDS measured", "रॉ वाटर टीडीएस मापा गया"),
                ChecklistTemplateItem("ro_sediment", "Sediment & carbon filter serviced", "सेडिमेंट और कार्बन फिल्टर सर्विस"),
                ChecklistTemplateItem("ro_membrane", "RO membrane & flow check", "आरओ मेम्ब्रेन और फ्लो जांच"),
                ChecklistTemplateItem("ro_pump", "Booster pump pressure checked", "बूस्टर पंप प्रेशर जांच"),
                ChecklistTemplateItem("ro_tds_out", "Purified water TDS calibrated", "शुद्ध पानी टीडीएस कैलिब्रेशन"),
            )
            key.contains("geyser") -> listOf(
                ChecklistTemplateItem("gy_mcb", "Power plug & MCB load verified", "पावर सॉकेट और एमसीबी जांच"),
                ChecklistTemplateItem("gy_coil", "Heating element continuity tested", "हीटिंग कॉइल कंटीन्यूटी जांच"),
                ChecklistTemplateItem("gy_thermo", "Thermostat cut-off calibrated", "थर्मोस्टेट ऑटो कट-ऑफ जांच"),
                ChecklistTemplateItem("gy_valve", "Safety & NRV pressure valve tested", "सेफ्टी और प्रेशर वाल्व जांच"),
                ChecklistTemplateItem("gy_leak", "Tank & pipe joints leak-free", "टैंक और पाइप लीकेज मुक्त जांच"),
            )
            key.contains("fan") -> listOf(
                ChecklistTemplateItem("fn_mount", "Downrod & canopy bolt tightened", "डाउनरॉड और कैनोपी बोल्ट जांच"),
                ChecklistTemplateItem("fn_cap", "Capacitor value tested/replaced", "कंडेनसर क्षमता जांच/बदलाव"),
                ChecklistTemplateItem("fn_bearing", "Bearing & shaft noise checked", "बेयरिंग और शाफ्ट आवाज जांच"),
                ChecklistTemplateItem("fn_reg", "Speed regulator & wiring verified", "स्पीड रेगुलेटर और वायरिंग जांच"),
            )
            key.contains("iron") -> listOf(
                ChecklistTemplateItem("ir_cord", "Mains cord & plug continuity", "पावर केबल और प्लग जांच"),
                ChecklistTemplateItem("ir_elem", "Heating element resistance tested", "हीटिंग एलिमेंट जांच"),
                ChecklistTemplateItem("ir_thermo", "Thermostat & indicator calibrated", "थर्मोस्टेट व इंडिकेटर सेटिंग"),
                ChecklistTemplateItem("ir_earth", "Shock/insulation safety test passed", "इंसुलेशन और शॉक सुरक्षा जांच"),
            )
            key.contains("plumb") -> listOf(
                ChecklistTemplateItem("pl_valve", "Main shut-off valve inspected", "मेन शट-ऑफ वाल्व जांच"),
                ChecklistTemplateItem("pl_joints", "Spindle/cartridge & washers fitted", "स्पिंडल और वॉशर फिटिंग"),
                ChecklistTemplateItem("pl_pressure", "Water flow & pressure tested", "पानी प्रेशर और फ्लो जांच"),
                ChecklistTemplateItem("pl_leak", "Joints tested for zero seepage", "सभी जोड़ों पर लीकेज जांच"),
            )
            key.contains("cctv") -> listOf(
                ChecklistTemplateItem("cc_cam", "Camera angle & focus aligned", "कैमरा एंगल और फोकस सेटिंग"),
                ChecklistTemplateItem("cc_power", "SMPS/PoE power supply verified", "पावर सप्लाई और वोल्टेज जांच"),
                ChecklistTemplateItem("cc_bnc", "BNC/RJ45 connectors crimped cleanly", "कनेक्टर और केबल सिग्नल जांच"),
                ChecklistTemplateItem("cc_dvr", "DVR/NVR hard disk recording active", "डीवीआर/एनवीआर रिकॉर्डिंग सक्रिय"),
                ChecklistTemplateItem("cc_app", "Mobile live-view app configured", "मोबाइल लाइव व्यू सेटअप पूर्ण"),
            )
            else -> listOf(
                ChecklistTemplateItem("gn_power", "Power supply & earthing inspected", "पावर सप्लाई और अर्थिंग जांच"),
                ChecklistTemplateItem("gn_diag", "Core fault diagnosed & fixed", "मुख्य खराबी की पहचान और सुधार"),
                ChecklistTemplateItem("gn_test", "Full load operational test completed", "लोड टेस्ट और कार्य जांच पूर्ण"),
                ChecklistTemplateItem("gn_clean", "Work area cleaned after repair", "मरम्मत के बाद कार्यस्थल सफाई"),
            )
        }
    }
}
