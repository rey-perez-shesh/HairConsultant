package com.hairconsultant.app.data

/**
 * Curated, source-grounded hairstyling knowledge that grounds the AI consultant chatbot
 * ([com.hairconsultant.app.data.remote.gemini.GeminiChatRepository]) so its suggestions are
 * reasoned from real hairstyling/dermatology guidance instead of a hard-coded decision tree.
 * Covers: face-shape principles, the Andre Walker hair-type system and its care needs, the two
 * chemical treatments this app tracks (rebonding, perming), lifestyle-fit considerations
 * (maintenance load, climate, workplace norms), hair colour by skin undertone and depth, barber
 * terms (clipper guards, fades and tapers), beards, styling products, scalp care, thinning hair,
 * and how often each kind of cut needs a trim. Health topics stay general and say when to see a
 * dermatologist; they never diagnose or name prescription treatments.
 *
 * Split into topic-sized [chunks] (rather than one long string) so
 * [com.hairconsultant.app.data.remote.gemini.HairKnowledgeRetriever] can embed and retrieve just
 * the passages relevant to a given question — real retrieval-augmented generation instead of
 * stuffing the whole knowledge base into every request.
 */
object HairKnowledgeBase {

    data class KnowledgeChunk(val title: String, val text: String)

    val chunks: List<KnowledgeChunk> = listOf(
        KnowledgeChunk(
            title = "Face shape: Oval",
            text = "Face shape - Oval: naturally balanced proportions; almost any length, " +
                "texture, or layering works."
        ),
        KnowledgeChunk(
            title = "Face shape: Round",
            text = """
                Face shape - Round: soft curves, similar width and length. Needs added
                height/angles — layers that lift the crown, side-swept asymmetry, or an
                elongating V-cut/deep side part. Avoid styles that add width at the cheeks (e.g.
                a blunt bob landing exactly at the jaw).
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Face shape: Square",
            text = """
                Face shape - Square: strong, angular jawline. Needs softening — waves, soft
                layers, side-swept fringe, or rounded curl shapes. Avoid sharp geometric cuts or
                blunt straight-across lines that echo the jaw's hard corners.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Face shape: Heart",
            text = """
                Face shape - Heart: wider forehead, narrower chin. Needs width added back at the
                jaw — chin-length bobs, waves/curls that flare at the jaw, or curtain
                bangs/fringe to soften and cover the wider forehead. Avoid extra volume piled at
                the crown, which exaggerates the taper.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Face shape: Diamond",
            text = """
                Face shape - Diamond: narrow forehead and chin, wide cheekbones. Needs width at
                the forehead (fringe, curtain bangs) and at the jaw (soft waves/layers), while
                avoiding styles that add more width at the cheekbone line (e.g. slicked-back,
                ear-exposing cuts).
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair type: Straight (Type 1)",
            text = """
                Hair type - Type 1 (Straight, Andre Walker system): no natural curl pattern.
                Shows sharp, clean lines well; tends to look flat at the crown without layers or
                a blunt cut for visual weight. Gets oily faster since scalp oil travels the
                length easily.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair type: Wavy (Type 2)",
            text = """
                Hair type - Type 2 (Wavy, A-C, Andre Walker system): loose S-waves. Naturally
                adds movement/volume without heaviness; holds styling reasonably well but
                frizzes in humidity, especially the looser-to-frizzier 2C end of the range.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair type: Curly (Type 3)",
            text = """
                Hair type - Type 3 (Curly, A-C, Andre Walker system; this app does not have a
                separate Coily/Type-4 category): defined spring/corkscrew curls, from
                marker-width (3A) to pencil-width or tighter (3C). Curls shrink hair's visible
                length, add natural volume/width, and need extra moisture — curly hair is drier
                by nature since scalp oil struggles to travel down the curl's bends. Cutting dry,
                curl-by-curl, avoids cutting the shape too short. General cutting note: curly
                hair is best cut dry on its natural, defined pattern — cutting it wet stretches
                the strand and can remove more shape than intended once it dries and shrinks
                back.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Chemical treatment: Rebonding",
            text = """
                Chemical treatment - Rebonding: a permanent chemical straightening process (a
                relaxing cream loosens the hair's natural bonds, a flat iron reshapes it
                straight, a neutralizer locks the new structure in). Effects last roughly 6-12
                months as hair grows out, but the treated portion never reverts. Meaningfully
                increases breakage risk and dryness because the hair shaft is chemically
                weakened; needs sulfate-free shampoo, frequent conditioning, limited heat
                styling, and trims every 6-8 weeks to manage split ends. Not advisable on hair
                that is already very thin, bleached, colored, or damaged, or on a sensitive
                scalp.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Chemical treatment: Perming",
            text = """
                Chemical treatment - Perming: chemically (or, for a digital perm, heat-assisted)
                restructures hair to curl rather than straighten it. A cold perm gives tighter,
                more defined curls and lasts about 2-4 months; a digital perm gives looser, more
                natural-looking waves and lasts about 4-8 months, generally with an easier
                air-dry routine afterward. Both are riskier on hair that is already bleached,
                over-processed, or chemically relaxed/rebonded — virgin, unprocessed hair holds a
                perm's curl best and suffers the least damage. Either chemical treatment
                (rebonding or perming) adds an ongoing maintenance step (special shampoo, regular
                trims, reduced heat styling) on top of whatever a haircut itself requires, and
                neither should be layered on top of the other or on already-compromised hair
                without a stylist's in-person assessment.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair length: what can be cut, growth and scales",
            text = """
                Hair length: a cut can only take length away, so a style is only possible if the
                hair is already at least as long as that style's longest section; anything longer
                has to be grown into. Scalp hair grows about half an inch (1.25 cm) a month, so
                going from a pixie to a bob takes roughly 12-18 months. Lengths are quoted as the
                stretched strand: waves hide about 10-25% of it and curls 25-50%, so curly hair
                looks shorter than it measures. Short, medium and long mean different things by
                gender: for men they go by length on top (short under 2 inches, medium 2-5, long
                past 5); for women they go by where the hair falls (short up to the chin, medium
                chin to shoulder, long past the shoulder; on straight hair chin length is about
                8-10 inches and shoulder length 12-14).
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Lifestyle fit: maintenance load",
            text = """
                Lifestyle fit - maintenance load: scales with length and how much daily styling a
                cut needs to hold its shape. Short, tapered, or heavily layered cuts need the
                least daily effort and the most frequent trims (every 4-6 weeks) to stay sharp;
                medium and long lengths need less frequent trims but more daily styling time
                (blow-drying, product) to look intentional.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Lifestyle fit: climate",
            text = """
                Lifestyle fit - climate: humid or hot climates make loose waves, curls, and coils
                more prone to frizz and volume expansion; shorter, tighter, or more heavily
                layered/tapered shapes hold their silhouette better in humidity than long,
                loosely-layered lengths.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Lifestyle fit: activity level",
            text = """
                Lifestyle fit - active/athletic routines (frequent workouts, sweat, helmets):
                favor shorter or easily tied-back lengths that need minimal daily restyling;
                chemically treated hair (rebonded or permed) needs extra care around chlorine and
                heavy sweating since both accelerate the treatment's breakdown and dryness.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Lifestyle fit: workplace norms",
            text = """
                Lifestyle fit - workplace norms: conservative dress codes generally read shorter,
                cleanly-shaped cuts (or long hair simply tied back) as polished with minimal
                daily effort; more elaborate layering or curl-heavy styles usually need more
                active daily styling to look intentional rather than undone.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair color: warm undertone",
            text = """
                Hair color for a warm skin undertone (golden, peachy or olive cast; gold jewelry
                flatters; wrist veins look greenish): shades with gold, copper or red in them echo
                the skin's warmth - Golden Blonde, Dark Blonde, Copper, Auburn, Chestnut, Light
                Brown. Very ashy or blue-based colors (platinum, silver, blue-black) can make
                warm skin look sallow or washed out.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair color: cool undertone",
            text = """
                Hair color for a cool skin undertone (pink, red or bluish cast; silver jewelry
                flatters; wrist veins look bluish): ash, icy and blue- or violet-based shades
                suit it - Jet Black, Soft Black, Dark Brown, Platinum, Silver, and fashion tones
                like Rose or Purple. Strong golden or orange-copper shades can bring out redness.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair color: neutral undertone",
            text = """
                Hair color for a neutral skin undertone (neither clearly golden nor pink; both
                gold and silver jewelry work): most shades suit it, so choose by the skin's depth
                and the contrast wanted - soft browns and dark blondes for a natural look, Copper
                or Platinum when a bolder change is the goal.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair color: skin depth and contrast",
            text = """
                Hair color and skin depth: a shade one or two levels from the natural color looks
                most natural and grows out gently. Very light or fair skin: soft blondes, light
                browns and coppers; jet black makes a strong, high-contrast look. Medium and tan
                skin: chestnut, caramel-like light browns, dark blonde and copper highlights;
                very pale platinum can wash out without toning. Brown and deep skin: rich dark
                browns and soft black, with warm copper, auburn or burgundy-rose tones for
                dimension; very light blondes need heavy lifting and can look flat against deep
                skin unless a bold contrast is the goal. Lightening dark hair several levels
                needs bleaching and a colorist; going darker is gentler on the hair.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Barber terms: clipper guard numbers",
            text = """
                Barber terms - clipper guard numbers: the number is how much hair the clipper
                leaves. #0 (no guard) about 1-2 mm, #1 about 3 mm (1/8 inch), #1.5 about 4.5 mm,
                #2 about 6 mm (1/4 inch), #3 about 10 mm (3/8 inch), #4 about 13 mm (1/2 inch),
                #5 about 16 mm, #6 about 19 mm, #7 about 22 mm, #8 about 25 mm (1 inch). Sizes vary
                a little between clipper brands. "Skin" or "bald" means taken down to the skin
                with a foil shaver or razor. Lower numbers show more scalp, so a #1-#2 on the
                sides reads very short and clean, while #3-#4 keeps visible hair and grows out
                more gently. Asking for a number is clearer than "short" or "a little off".
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Barber terms: fades and tapers",
            text = """
                Barber terms - fades and tapers: a fade blends the sides and back from very short
                (often skin) at the bottom to longer hair higher up. Its height is where the
                shortest part starts: a low fade stays just above the ears and is the most
                subtle; a mid fade starts around the temples; a high fade starts near the top of
                the sides for the boldest contrast. A skin or bald fade goes down to bare skin; a
                drop fade curves down behind the ear; a burst fade arcs around the ear and leaves
                the back longer. A taper only shortens the sideburns and the neckline and keeps
                more length on the sides: more conservative, office-friendly, and it grows out
                more gracefully than a fade.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Barber terms: other cuts, finishes, and how to ask",
            text = """
                Barber terms - other cuts and finishes: an undercut clips the sides and back to
                one short length with no blending, leaving a much longer top (a sharp, deliberate
                disconnection). A line-up (edge-up, shape-up) sharpens the edges at the forehead,
                temples and around the ears with a trimmer; it looks crisp but grows out within
                days. The neckline can be blocked (a straight squared line, sharp but untidy
                soonest), rounded, or tapered (fading into the neck, the most natural grow-out).
                Scissor-over-comb blends the sides with scissors for a softer finish than
                clippers; texturizing (point cutting, thinning shears) removes bulk and adds
                movement. How to ask a barber: bring a photo, give the guard number for the
                sides, fade or taper and its height, how much length to keep on top (in inches or
                centimetres), the neckline, and mention cowlicks or a crown swirl.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Beard styles by face shape",
            text = """
                Beard styles by face shape: a beard reshapes the jaw and chin, using the same
                balancing idea as a haircut. Round face: keep the cheeks and sides short and let
                the chin grow longer and slightly squared (short boxed beard with a longer chin,
                goatee, extended goatee, Van Dyke) to add length; avoid wide, full sides. Square
                face: soften the strong jaw with a beard that is rounded or a little fuller at
                the chin (circle beard, rounded full beard) and shorter on the sides. Heart face:
                add weight at the chin and jaw to balance the wider forehead (full beard,
                Garibaldi, fuller short boxed beard). Diamond face: fuller at the chin and jaw,
                kept short high on the cheeks so the cheekbones don't look wider. Oval face: most
                styles suit it; keep the shape balanced. Stubble (3-5 days of growth) adds jaw
                definition on any face shape. With a fade haircut, the sideburns can be faded
                into the beard (a beard fade) so the two connect smoothly.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Beard care, patchy beards and trims",
            text = """
                Beard care: set the neckline about one to two finger-widths above the Adam's apple
                (trimming it higher makes the jaw look weaker), and keep the cheek line natural or
                only slightly lowered. Give a new beard 4-6 weeks before judging gaps, since
                patches often fill in; a patchy beard looks fuller kept short (heavy stubble or a
                short boxed beard) or in a style centred on the chin and mustache (goatee, Van
                Dyke). Wash it 2-3 times a week with a gentle beard wash, and use beard oil or
                balm daily to soften the hair and moisturize the skin underneath, which prevents
                itch and beard flakes. Trims: stubble every 2-3 days, short beards weekly, longer
                beards every 2-4 weeks to keep the shape. Curly beard hair is prone to razor bumps
                and ingrown hairs; not shaving too close and shaving with the grain helps, and
                painful or infected bumps need a dermatologist.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair products: what each one does",
            text = """
                Hair products - what each does: pomade gives shine and smooth, slick control
                (oil-based resists water but needs repeated washing to remove; water-based washes
                out easily and can be re-wet to restyle). Wax: medium-firm, pliable hold with low
                to medium shine. Clay: strong hold with a matte finish that adds thickness and
                texture, ideal for textured short cuts like a French crop or quiff. Paste: medium
                hold, low to medium shine, flexible, an all-rounder for short and medium cuts.
                Cream: light hold with a natural finish that tames frizz on longer, wavy or curly
                hair. Gel: strong hold and a wet look that dries hard; on curls, scrunching it
                once dry keeps the definition without the crunch. Mousse: light hold and volume
                at the roots, applied to damp hair before blow-drying. Sea salt spray: gritty,
                beachy texture as a pre-styler, but drying if used daily. Hairspray: finishing
                hold. Leave-in conditioner and curl cream: moisture, detangling and curl
                definition. Heat protectant: before any blow-drying, flat-ironing or curling.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Hair products: choosing for hair type and climate",
            text = """
                Hair products - choosing them: fine or thin hair needs lightweight, matte
                products (clay, paste, mousse, sea salt spray) in small amounts; heavy oils, wax
                and oil-based pomade weigh it down and make the scalp show. Thick or coarse hair
                handles stronger hold (pomade, wax, firm cream). Curly and wavy hair needs
                moisture first (leave-in conditioner, curl cream), then gel or mousse for
                definition, applied to very wet hair and not brushed once dry; sulfate-free
                shampoo keeps curls and chemically treated hair from drying out. In hot, humid
                weather, matte clays and stronger-hold products keep their shape better, an
                anti-frizz cream or serum helps waves and curls, and water-based products soften
                with sweat. How to apply: start with a fingertip-sized amount, warm it between
                the palms, work it in from back to front and roots to ends, then shape; adding
                more is easier than removing too much. Heavy product build-up makes hair limp; an
                occasional clarifying shampoo removes it (less often on coloured hair).
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Scalp care: dandruff, oily and dry scalp",
            text = """
                Scalp care: losing about 50-100 hairs a day is normal. Dandruff (white or
                yellowish flakes, often itchy) comes from an overgrowth of a yeast that lives on
                every scalp, not from being dirty. Over-the-counter dandruff shampoos with zinc
                pyrithione, selenium sulfide, ketoconazole, salicylic acid or coal tar control
                it: leave the lather on for about 5 minutes, use it 2-3 times a week until it
                clears, then less often, and switch ingredients if one stops working. An oily
                scalp can be washed daily with a gentle shampoo, keeping heavy oils and pomade
                off the roots. A dry, tight scalp with small fine flakes does better with less
                frequent washing, lukewarm water and a moisturizing shampoo. Short cuts and
                thinning hair leave the scalp open to sunburn, so a hat or a scalp sunscreen
                helps outdoors. Avoid chemical treatments (rebonding, perms, colour) on an
                irritated or broken scalp. See a dermatologist if flaking or itch doesn't improve
                after a few weeks of dandruff shampoo, or with red, swollen, crusted or painful
                patches.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Thinning hair and hair loss",
            text = """
                Thinning hair and hair loss: gradual thinning that runs in the family is very
                common - in men a receding hairline at the temples or a thinning crown, in women
                a widening part. Effective treatments exist and work best started early, so a
                dermatologist should confirm the cause and recommend one. Heavy shedding that
                starts 2-3 months after high stress, an illness or high fever, childbirth,
                surgery or crash dieting is usually temporary and grows back within months. Tight
                ponytails, buns, braids and extensions pull at the hairline and can cause lasting
                loss over time, so loosen and vary them. Hair snapping partway along its length
                is breakage from heat, bleach or chemical treatments, not loss from the root. See
                a dermatologist promptly for sudden or patchy loss (round bald spots), hair coming
                out in clumps, or loss with itching, pain, redness or scaling. Cuts that make
                thinning less visible: shorter is better - a buzz cut, or a short textured crop
                or French crop with a matte product; avoid comb-overs and long, flat, heavy
                styles. For women, blunt bob or lob lines make the ends look thicker, soft layers
                add volume, and moving the part helps; very long, fine hair looks thinnest at the
                ends.
            """.trimIndent()
        ),
        KnowledgeChunk(
            title = "Trim schedule: how often each cut needs a trim",
            text = """
                Trim schedule: skin and bald fades need a clean-up every 1-2 weeks to stay crisp,
                other fades and short tapered cuts every 2-4 weeks, and a buzz cut every 1-3
                weeks (easy to keep up at home with clippers). Short cuts without a fade (crew
                cut, side part, French crop) last about 4-6 weeks, medium men's cuts (quiff,
                pompadour, curtains) about 4-8 weeks. A pixie needs a trim every 4-6 weeks, bobs
                and lobs every 6-8 weeks to keep their line, and a fringe or bangs every 2-4 weeks
                between full cuts. Long hair can go 8-12 weeks, mainly to remove split ends;
                curly hair about 8-12 weeks, cut dry. Rebonded or permed hair needs a trim every
                6-8 weeks. Trimming doesn't make hair grow faster, since growth happens at the
                scalp, but a light "dusting" every 10-12 weeks while growing hair out stops split
                ends from travelling up and breaking off the length.
            """.trimIndent()
        )
    )

    /**
     * Every chunk's text joined, for callers that want the whole knowledge base rather than a
     * retrieved subset (e.g. a fallback if retrieval itself fails).
     */
    val referenceText: String
        get() = chunks.joinToString(separator = "\n\n") { it.text }
}
