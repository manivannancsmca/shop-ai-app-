/*
 * Simple drawings for products without a photo.
 * Every drawing is made for the same paper: 200 wide and 150 high.
 *
 * To add a drawing: write one more entry in DRAWINGS. The key is a word from the product name, in small letters.
 */

const LEAF = "#4ea63f";
const LEAF_DARK = "#2b7a35";
const STEM = "#7a5230";
const WHITE = "#ffffff";
const LINE = "#c9d3ce";

const DRAWINGS = {
  // Fruits & Vegetables
  banana: (
    <>
      <path d="M52 40 C54 92 96 122 154 106 C158 104 158 98 153 97 C112 98 80 78 66 38 z" fill="#f2b51d" />
      <path d="M62 36 C70 82 108 104 158 84 C162 82 161 76 156 76 C118 82 90 66 76 34 z" fill="#ffd43b" />
      <path d="M51 41 L58 22 L70 20 L77 35 z" fill="#8a6a1f" />
      <path d="M150 97 l9 1 l-2 9 l-8 1 z M153 76 l9 0 l-1 9 l-8 1 z" fill="#5f4a17" />
    </>
  ),
  tomato: (
    <>
      <circle cx="72" cy="88" r="36" fill="#d43a2a" />
      <circle cx="126" cy="84" r="42" fill="#e94b35" />
      <ellipse cx="110" cy="68" rx="10" ry="6" fill={WHITE} opacity="0.35" transform="rotate(-35 110 68)" />
      <path d="M126 50 l-20 -6 l14 -4 l-4 -14 l12 10 l12 -9 l-3 14 l15 5 l-20 5 z" fill={LEAF_DARK} />
      <path d="M66 58 l-14 -2 l9 -6 l-2 -10 l9 6 l9 -5 l-2 10 l8 5 z" fill={LEAF} />
    </>
  ),
  apple: (
    <>
      <path d="M100 48 C78 30 46 44 48 80 C50 112 74 136 92 128 Q100 124 108 128 C126 136 150 112 152 80 C154 44 122 30 100 48 z" fill="#d9362f" />
      <path d="M64 62 C58 70 57 82 60 94" fill="none" stroke={WHITE} strokeWidth="7" strokeLinecap="round" opacity="0.4" />
      <path d="M100 50 C99 36 102 26 108 18" fill="none" stroke={STEM} strokeWidth="5" strokeLinecap="round" />
      <path d="M106 34 C112 16 132 14 144 20 C138 36 120 42 106 34 z" fill={LEAF} />
    </>
  ),
  orange: (
    <>
      <circle cx="82" cy="78" r="48" fill="#f58a1f" />
      <path d="M82 32 C88 16 106 14 118 20 C112 36 96 40 82 32 z" fill={LEAF} />
      <circle cx="136" cy="100" r="34" fill="#f58a1f" />
      <circle cx="136" cy="100" r="29" fill="#fff0d2" />
      <circle cx="136" cy="100" r="25" fill="#ffac3d" />
      <path d="M136 75 v50 M111 100 h50 M118 82 l36 36 M154 82 l-36 36" stroke="#fff0d2" strokeWidth="3" />
    </>
  ),
  carrot: (
    <>
      <path d="M124 40 C130 22 142 14 154 12 C152 22 160 20 168 22 C164 34 154 46 140 54 z" fill={LEAF} />
      <path d="M118 40 Q140 40 142 62 L48 130 Q36 136 42 124 z" fill="#f07a1c" />
      <path d="M104 58 l12 12 M88 78 l10 11 M72 98 l8 9" stroke="#c95b0c" strokeWidth="4" strokeLinecap="round" />
    </>
  ),
  broccoli: (
    <>
      <path d="M86 82 h28 l-4 48 q-10 6 -20 0 z" fill="#9ccb6a" />
      <path d="M88 96 L66 80 M112 96 L134 80" stroke="#9ccb6a" strokeWidth="12" strokeLinecap="round" />
      <g fill={LEAF_DARK}>
        <circle cx="64" cy="66" r="22" />
        <circle cx="136" cy="66" r="22" />
        <circle cx="100" cy="72" r="24" />
      </g>
      <g fill={LEAF}>
        <circle cx="82" cy="44" r="22" />
        <circle cx="118" cy="44" r="22" />
        <circle cx="100" cy="58" r="16" />
      </g>
    </>
  ),

  // Dairy & Eggs
  milk: (
    <>
      <path d="M70 50 L82 26 H118 L130 50 z" fill="#dfeaf5" />
      <rect x="80" y="12" width="40" height="15" rx="3" fill="#2f6fc0" />
      <rect x="70" y="50" width="60" height="88" rx="4" fill={WHITE} stroke={LINE} strokeWidth="2" />
      <path d="M71 88 Q86 76 100 88 T129 88 V134 a4 4 0 0 1 -4 4 H75 a4 4 0 0 1 -4 -4 z" fill="#3d86d8" />
      <Label x={100} y={74} text="MILK" colour="#2f6fc0" />
    </>
  ),
  egg: (
    <>
      <g fill="#e2a878">
        <ellipse cx="56" cy="70" rx="17" ry="23" />
        <ellipse cx="100" cy="70" rx="17" ry="23" />
        <ellipse cx="144" cy="70" rx="17" ry="23" />
      </g>
      <g fill="#f0c39b">
        <ellipse cx="78" cy="76" rx="18" ry="25" />
        <ellipse cx="122" cy="76" rx="18" ry="25" />
      </g>
      <path d="M26 84 q11 12 22 0 q11 12 22 0 q15 12 30 0 q15 12 30 0 q11 12 22 0 q11 12 22 0 l-10 40 q-1 5 -7 5 H43 q-6 0 -7 -5 z" fill="#a9b0a4" />
      <path d="M44 106 H156" stroke="#8d9589" strokeWidth="4" strokeLinecap="round" />
    </>
  ),
  yogurt: (
    <>
      <path d="M56 50 H144 L134 124 q-1 8 -9 8 H75 q-8 0 -9 -8 z" fill={WHITE} stroke={LINE} strokeWidth="2" />
      <path d="M61 86 H139 L134 124 q-1 8 -9 8 H75 q-8 0 -9 -8 z" fill="#8fcf74" />
      <rect x="50" y="38" width="100" height="14" rx="7" fill={LEAF} />
      <Label x={100} y={74} text="YOGURT" colour={LEAF_DARK} />
      <circle cx="90" cy="110" r="9" fill="#d9365a" />
      <circle cx="110" cy="112" r="9" fill="#c12a4d" />
    </>
  ),
  cheese: (
    <>
      <path d="M36 82 L128 40 Q160 50 164 82 z" fill="#ffd964" />
      <path d="M36 82 H164 V122 H36 z" fill="#f6b92c" />
      <circle cx="66" cy="102" r="9" fill="#d99813" />
      <circle cx="112" cy="106" r="7" fill="#d99813" />
      <circle cx="144" cy="96" r="6" fill="#d99813" />
    </>
  ),

  // Bakery
  bread: (
    <>
      <path d="M58 60 C40 34 70 26 96 28 H140 C170 28 176 48 160 62 V116 q0 8 -8 8 H60 z" fill="#a8662c" />
      <path d="M36 62 C22 42 40 30 66 30 C94 30 110 42 96 62 V116 q0 8 -8 8 H44 q-8 0 -8 -8 z" fill="#b87636" />
      <path d="M44 62 C34 46 48 38 66 38 C86 38 98 46 88 62 V112 q0 4 -4 4 H48 q-4 0 -4 -4 z" fill="#edc88f" />
      <path d="M118 42 l10 14 M140 42 l10 14" stroke="#7f4a1b" strokeWidth="5" strokeLinecap="round" />
    </>
  ),
  roll: (
    <>
      <ellipse cx="100" cy="58" rx="38" ry="28" fill="#c98540" />
      <ellipse cx="64" cy="96" rx="40" ry="30" fill="#d9964c" />
      <ellipse cx="138" cy="96" rx="40" ry="30" fill="#e0a25a" />
      <path d="M48 88 q16 -12 32 0 M122 88 q16 -12 32 0 M86 48 q14 -10 28 0" fill="none" stroke="#fbe3ba" strokeWidth="6" strokeLinecap="round" />
    </>
  ),

  // Meat & Seafood
  chicken: (
    <>
      <ellipse cx="100" cy="112" rx="78" ry="18" fill={WHITE} stroke={LINE} strokeWidth="2" />
      <path d="M38 88 C40 52 86 44 108 62 C120 74 112 108 76 110 C54 112 38 104 38 88 z" fill="#f2a99a" />
      <path d="M92 84 C96 50 142 42 160 66 C172 86 152 110 122 110 C102 110 90 100 92 84 z" fill="#f8bfb0" />
      <path d="M106 80 C112 64 132 58 146 66 M52 84 C56 70 70 64 84 66" fill="none" stroke={WHITE} strokeWidth="5" strokeLinecap="round" opacity="0.7" />
      <path d="M94 54 C86 40 96 28 104 24 C114 34 112 48 94 54 z" fill={LEAF} />
    </>
  ),
  fish: (
    <>
      <path d="M150 76 L184 48 Q176 76 184 104 z" fill="#5c86a3" />
      <path d="M80 48 Q104 22 126 46 z" fill="#5c86a3" />
      <path d="M18 78 C44 34 112 32 158 76 C112 122 44 118 18 78 z" fill="#7fa9c4" />
      <path d="M22 84 C50 100 108 104 150 82 C108 122 46 114 22 84 z" fill="#d8e6ee" />
      <circle cx="48" cy="70" r="6" fill={WHITE} />
      <circle cx="48" cy="70" r="3" fill="#14211f" />
      <path d="M68 54 Q78 76 68 98 M92 62 q8 10 0 20 M112 62 q8 10 0 20" fill="none" stroke="#5c86a3" strokeWidth="4" strokeLinecap="round" />
    </>
  ),

  // Pantry & Staples
  rice: (
    <>
      <path d="M62 24 H138 L146 34 V130 q0 6 -6 6 H60 q-6 0 -6 -6 V34 z" fill="#1f4f8f" />
      <path d="M62 24 H138 L146 34 H54 z" fill="#163a6b" />
      <circle cx="100" cy="78" r="33" fill="#f4e3b5" />
      <Label x={100} y={75} text="RICE" colour="#1f4f8f" />
      <path d="M80 92 l9 -4 M94 96 l10 -3 M108 91 l9 3" stroke={WHITE} strokeWidth="5" strokeLinecap="round" />
      <rect x="54" y="118" width="92" height="7" fill="#f4bc1f" />
    </>
  ),
  oil: (
    <>
      <rect x="89" y="10" width="22" height="16" rx="3" fill="#24402b" />
      <path d="M91 26 H109 V46 Q128 54 128 72 V130 q0 8 -8 8 H80 q-8 0 -8 -8 V72 Q72 54 91 46 z" fill="#8a9a26" />
      <path d="M80 72 q0 -10 9 -15" fill="none" stroke={WHITE} strokeWidth="4" strokeLinecap="round" opacity="0.5" />
      <rect x="72" y="78" width="56" height="40" fill="#f7efd2" />
      <Label x={100} y={95} text="OLIVE" colour="#4c5b14" />
      <ellipse cx="94" cy="107" rx="7" ry="5" fill="#6b7a1c" />
      <ellipse cx="108" cy="107" rx="7" ry="5" fill="#4c5b14" />
    </>
  ),

  // Snacks & Chocolates
  nuts: (
    <>
      <g fill="#b9753a">
        <ellipse cx="66" cy="66" rx="16" ry="11" transform="rotate(-25 66 66)" />
        <ellipse cx="100" cy="52" rx="16" ry="11" transform="rotate(15 100 52)" />
        <ellipse cx="136" cy="66" rx="16" ry="11" transform="rotate(35 136 66)" />
      </g>
      <g fill="#e6bd85">
        <ellipse cx="84" cy="68" rx="15" ry="10" transform="rotate(40 84 68)" />
        <ellipse cx="118" cy="68" rx="15" ry="10" transform="rotate(-30 118 68)" />
      </g>
      <path d="M36 74 H164 C162 108 138 130 100 130 C62 130 38 108 36 74 z" fill="#3f8f4a" />
      <path d="M36 74 H164 q0 8 -2 14 H38 q-2 -6 -2 -14 z" fill="#2b7a35" />
    </>
  ),
  chips: (
    <>
      <path d="M58 22 l7 6 l7 -6 l7 6 l7 -6 l7 6 l7 -6 l7 6 l7 -6 l7 6 l7 -6 l7 6 l7 -6 L148 76 L142 134 l-7 -6 l-7 6 l-7 -6 l-7 6 l-7 -6 l-7 6 l-7 -6 l-7 6 l-7 -6 l-7 6 l-7 -6 l-7 6 L52 76 z" fill="#d8342b" />
      <ellipse cx="100" cy="98" rx="30" ry="17" fill="#ffd25e" transform="rotate(-12 100 98)" />
      <path d="M82 98 q18 -12 36 -4" fill="none" stroke="#d99b1e" strokeWidth="4" strokeLinecap="round" />
      <Label x={100} y={66} text="CHIPS" colour={WHITE} />
    </>
  ),
  chocolate: (
    <>
      <rect x="58" y="16" width="84" height="80" rx="5" fill="#5b3420" />
      <path d="M86 18 V96 M114 18 V96 M58 44 H142 M58 70 H142" stroke="#3f2314" strokeWidth="4" />
      <path d="M52 76 l10 -6 l10 6 l10 -6 l9 6 l9 -6 l9 6 l9 -6 l10 6 l10 -6 l10 6 V130 q0 6 -6 6 H58 q-6 0 -6 -6 z" fill="#7b3fa0" />
      <Label x={100} y={114} text="COCOA" colour="#f4d27a" />
    </>
  ),

  // Beverages
  juice: (
    <>
      <rect x="84" y="10" width="32" height="14" rx="3" fill="#f07a1c" />
      <path d="M86 24 H114 V38 Q132 46 132 64 V128 q0 10 -10 10 H78 q-10 0 -10 -10 V64 Q68 46 86 38 z" fill="#ffb03a" />
      <path d="M77 66 q1 -11 9 -16" fill="none" stroke={WHITE} strokeWidth="5" strokeLinecap="round" opacity="0.6" />
      <rect x="68" y="72" width="64" height="44" fill={WHITE} />
      <circle cx="100" cy="94" r="16" fill="#f58a1f" />
      <path d="M100 80 v28 M86 94 h28" stroke="#ffd9a3" strokeWidth="3" />
    </>
  ),
  cola: (
    <>
      <rect x="88" y="8" width="24" height="12" rx="3" fill="#c5281f" />
      <path d="M90 20 H110 V42 Q126 54 126 76 V128 q0 10 -10 10 H84 q-10 0 -10 -10 V76 Q74 54 90 42 z" fill="#3b1a12" />
      <path d="M82 74 q1 -12 9 -20" fill="none" stroke={WHITE} strokeWidth="4" strokeLinecap="round" opacity="0.4" />
      <rect x="74" y="78" width="52" height="34" fill="#c5281f" />
      <Label x={100} y={100} text="COLA" colour={WHITE} />
    </>
  ),

  // Household Essentials
  soap: (
    <>
      <path d="M94 12 H122 q6 0 6 6 v4 H108 v14 H94 z" fill="#f4bc1f" />
      <path d="M84 36 H116 Q134 44 134 62 V128 q0 10 -10 10 H76 q-10 0 -10 -10 V62 Q66 44 84 36 z" fill="#35a457" />
      <rect x="74" y="68" width="52" height="48" rx="6" fill={WHITE} />
      <Label x={100} y={88} text="SOAP" colour={LEAF_DARK} />
      <circle cx="88" cy="103" r="6" fill="#a9d8f0" />
      <circle cx="102" cy="105" r="4" fill="#a9d8f0" />
      <circle cx="112" cy="100" r="5" fill="#a9d8f0" />
    </>
  ),
  laundry: (
    <>
      <rect x="70" y="12" width="34" height="20" rx="4" fill="#f07a1c" />
      <path d="M64 32 H112 L146 58 V128 q0 10 -10 10 H64 q-10 0 -10 -10 V42 q0 -10 10 -10 z" fill="#2f7fd0" />
      <path d="M116 56 L132 68 V92 H116 z" fill="#eaf3fc" />
      <circle cx="86" cy="92" r="24" fill={WHITE} />
      <path d="M72 94 q7 -10 14 0 t14 0" fill="none" stroke="#2f7fd0" strokeWidth="5" strokeLinecap="round" />
    </>
  ),

  // Frozen Food
  peas: (
    <>
      <path d="M58 20 H142 L150 134 H50 z" fill="#3d86d8" />
      <path d="M56 48 H144 L147 98 H53 z" fill={WHITE} />
      <g fill={LEAF}>
        <circle cx="76" cy="82" r="10" />
        <circle cx="98" cy="86" r="11" />
        <circle cx="122" cy="82" r="10" />
      </g>
      <Label x={100} y={66} text="PEAS" colour="#2f6fc0" />
      <path d="M100 104 v24 M90 110 l20 12 M110 110 l-20 12" stroke={WHITE} strokeWidth="4" strokeLinecap="round" />
    </>
  ),

  // Breakfast & Cereals
  cereal: (
    <>
      <path d="M54 26 H124 V136 H54 z" fill="#f4bc1f" />
      <path d="M124 26 L146 16 V126 L124 136 z" fill="#d99813" />
      <path d="M54 26 L76 16 H146 L124 26 z" fill="#ffd964" />
      <Label x={89} y={52} text="FLAKES" colour="#8f3405" />
      <path d="M62 88 H116 Q114 118 89 118 Q64 118 62 88 z" fill={WHITE} />
      <g fill="#c98540">
        <ellipse cx="76" cy="84" rx="9" ry="5" />
        <ellipse cx="92" cy="80" rx="9" ry="5" />
        <ellipse cx="104" cy="85" rx="8" ry="5" />
      </g>
    </>
  ),

  // Spices & Masala
  masala: (
    <>
      <rect x="68" y="14" width="64" height="22" rx="5" fill="#a8662c" />
      <path d="M72 36 H128 Q140 44 140 58 V126 q0 12 -12 12 H72 q-12 0 -12 -12 V58 Q60 44 72 36 z" fill="#fbe3ba" />
      <path d="M60 66 Q80 56 100 66 T140 66 V126 q0 12 -12 12 H72 q-12 0 -12 -12 z" fill="#d8582b" />
      <rect x="66" y="82" width="68" height="32" rx="4" fill={WHITE} />
      <Label x={100} y={103} text="MASALA" colour="#a5361a" />
    </>
  ),

  // Pulses & Beans
  dal: (
    <>
      <path d="M46 74 Q100 20 154 74 z" fill="#f4bc1f" />
      <g fill="#d99813">
        <ellipse cx="84" cy="62" rx="7" ry="5" />
        <ellipse cx="104" cy="54" rx="7" ry="5" />
        <ellipse cx="122" cy="64" rx="7" ry="5" />
        <ellipse cx="66" cy="69" rx="6" ry="4" />
      </g>
      <path d="M34 74 H166 C164 110 138 132 100 132 C62 132 36 110 34 74 z" fill="#b0622c" />
      <path d="M34 74 H166 q0 8 -2 14 H36 q-2 -6 -2 -14 z" fill="#8a4a1e" />
    </>
  ),

  // Flour & Sugar
  flour: (
    <>
      <path d="M62 24 q38 -12 76 0 l-6 14 H68 z" fill="#e8d3ac" />
      <path d="M68 38 H132 Q150 70 146 128 q-1 10 -10 10 H64 q-9 0 -10 -10 Q50 70 68 38 z" fill="#f7ead0" stroke="#dcc79c" strokeWidth="2" />
      <path d="M68 38 H132" stroke="#a8662c" strokeWidth="5" strokeLinecap="round" />
      <path d="M100 68 V108 M100 78 l-12 -8 M100 78 l12 -8 M100 92 l-12 -8 M100 92 l12 -8" fill="none" stroke="#d99813" strokeWidth="5" strokeLinecap="round" />
      <Label x={100} y={126} text="FLOUR" colour={STEM} />
    </>
  ),

  // Noodles & Pasta
  noodle: (
    <>
      <path d="M120 60 L160 8 M132 62 L172 18" stroke="#a8662c" strokeWidth="5" strokeLinecap="round" />
      <path d="M46 74 Q46 44 74 48 Q90 28 112 46 Q152 40 154 74 z" fill="#ffd964" />
      <path d="M58 70 q8 -18 20 -4 t20 -4 t20 2 t22 4 M74 56 q12 -10 22 0 t24 2" fill="none" stroke="#e0a017" strokeWidth="4" strokeLinecap="round" />
      <path d="M34 72 H166 C164 108 140 128 122 130 H78 C60 128 36 108 34 72 z" fill="#d8342b" />
      <path d="M42 90 H158" stroke={WHITE} strokeWidth="4" strokeDasharray="10 8" />
      <rect x="76" y="128" width="48" height="8" rx="3" fill="#a3241d" />
    </>
  ),

  // Sauces & Spreads
  sauce: (
    <>
      <path d="M94 8 H106 L112 34 H88 z" fill="#f4bc1f" />
      <path d="M86 34 H114 Q134 48 134 72 V128 q0 10 -10 10 H76 q-10 0 -10 -10 V72 Q66 48 86 34 z" fill="#d8342b" />
      <path d="M75 74 q1 -14 10 -22" fill="none" stroke={WHITE} strokeWidth="5" strokeLinecap="round" opacity="0.5" />
      <rect x="66" y="78" width="68" height="38" fill={WHITE} />
      <Label x={100} y={102} text="SAUCE" colour="#a3241d" />
    </>
  ),

  // Pickles & Chutneys
  pickle: (
    <>
      <path d="M66 16 H134 V34 H66 z" fill="#4f7a2c" />
      <rect x="56" y="34" width="88" height="104" rx="16" fill="#f0b23c" />
      <g fill="#7fa83a">
        <ellipse cx="78" cy="60" rx="14" ry="9" transform="rotate(-20 78 60)" />
        <ellipse cx="116" cy="56" rx="14" ry="9" transform="rotate(25 116 56)" />
        <ellipse cx="100" cy="126" rx="15" ry="8" />
      </g>
      <rect x="56" y="76" width="88" height="36" fill={WHITE} />
      <Label x={100} y={99} text="PICKLE" colour="#4f7a2c" />
    </>
  ),

  // Biscuits & Cookies
  cookie: (
    <>
      <circle cx="126" cy="60" r="38" fill="#b9753a" />
      <circle cx="78" cy="88" r="44" fill="#d9964c" />
      <g fill="#5b3420">
        <circle cx="62" cy="74" r="6" />
        <circle cx="86" cy="66" r="5" />
        <circle cx="94" cy="94" r="7" />
        <circle cx="68" cy="104" r="6" />
        <circle cx="130" cy="42" r="5" />
        <circle cx="146" cy="62" r="6" />
      </g>
    </>
  ),

  // Indian Sweets
  laddu: (
    <>
      <g fill="#f2a22a">
        <circle cx="100" cy="50" r="28" />
        <circle cx="68" cy="90" r="29" />
        <circle cx="132" cy="90" r="29" />
      </g>
      <g fill="#4f7a2c">
        <ellipse cx="100" cy="38" rx="8" ry="4" transform="rotate(-20 100 38)" />
        <ellipse cx="68" cy="78" rx="8" ry="4" transform="rotate(15 68 78)" />
        <ellipse cx="132" cy="78" rx="8" ry="4" transform="rotate(-15 132 78)" />
      </g>
      <path d="M22 108 H178 Q170 132 140 132 H60 Q30 132 22 108 z" fill="#c9d3ce" />
      <path d="M22 108 H178 l-3 8 H25 z" fill="#a9b7b0" />
    </>
  ),

  // Tea & Coffee
  tea: (
    <>
      <path d="M82 40 q-10 -12 0 -22 M104 40 q-10 -12 0 -22" fill="none" stroke="#a9b7b0" strokeWidth="5" strokeLinecap="round" />
      <path d="M136 66 h10 a18 18 0 0 1 0 36 h-14" fill="none" stroke="#2f7fd0" strokeWidth="9" />
      <path d="M48 54 H138 V84 Q138 122 104 122 H82 Q48 122 48 84 z" fill="#3d86d8" />
      <ellipse cx="93" cy="54" rx="45" ry="10" fill="#a8662c" />
      <path d="M34 128 H154 q-6 10 -20 10 H54 q-14 0 -20 -10 z" fill="#2f6fc0" />
    </>
  ),

  // Dry Fruits & Seeds
  almond: (
    <>
      <g fill="#b9753a">
        <path d="M100 18 Q130 48 100 76 Q70 48 100 18 z" />
        <path d="M52 62 Q92 64 88 104 Q48 102 52 62 z" />
        <path d="M148 62 Q108 64 112 104 Q152 102 148 62 z" />
      </g>
      <g fill="none" stroke="#8a4a1e" strokeWidth="3" strokeLinecap="round">
        <path d="M100 30 V64" />
        <path d="M62 72 L80 95" />
        <path d="M138 72 L120 95" />
      </g>
      <ellipse cx="100" cy="122" rx="22" ry="12" fill="#e6bd85" />
      <path d="M84 122 H116" stroke="#b9753a" strokeWidth="3" strokeLinecap="round" />
    </>
  ),

  // Ready to Eat
  meal: (
    <>
      <path d="M80 38 q-9 -11 0 -20 M100 34 q-9 -11 0 -20 M120 38 q-9 -11 0 -20" fill="none" stroke="#a9b7b0" strokeWidth="5" strokeLinecap="round" />
      <ellipse cx="100" cy="66" rx="66" ry="18" fill="#2f3a36" />
      <ellipse cx="100" cy="66" rx="56" ry="13" fill="#e0702a" />
      <g fill="#fff3dc">
        <rect x="74" y="58" width="16" height="11" rx="2" />
        <rect x="100" y="62" width="16" height="11" rx="2" />
        <rect x="118" y="55" width="14" height="10" rx="2" />
      </g>
      <path d="M34 66 Q36 128 78 130 H122 Q164 128 166 66 Q160 84 100 84 Q40 84 34 66 z" fill="#46534e" />
    </>
  ),

  // Ice Cream & Desserts
  cone: (
    <>
      <path d="M66 72 L100 142 L134 72 z" fill="#d9964c" />
      <path d="M78 74 L110 122 M100 74 L118 104 M122 74 L90 122 M100 74 L82 104" stroke="#a8662c" strokeWidth="3" />
      <circle cx="80" cy="58" r="23" fill="#f7b6c8" />
      <circle cx="120" cy="58" r="23" fill="#fff0c2" />
      <circle cx="100" cy="34" r="23" fill="#8a5232" />
      <circle cx="100" cy="10" r="7" fill="#d8342b" />
    </>
  ),

  // Baby Care
  feeder: (
    <>
      <path d="M92 22 q0 -14 8 -14 t8 14 l6 14 H86 z" fill="#f0c39b" />
      <rect x="74" y="36" width="52" height="16" rx="5" fill="#f07ba0" />
      <path d="M76 52 H124 Q134 60 134 72 V126 q0 12 -12 12 H78 q-12 0 -12 -12 V72 Q66 60 76 52 z" fill="#e6f1fb" stroke="#b9d3ea" strokeWidth="2" />
      <path d="M67 84 H133 V126 q0 11 -11 11 H78 q-11 0 -11 -11 z" fill={WHITE} />
      <path d="M118 74 h14 M122 90 h10 M118 106 h14" stroke="#3d86d8" strokeWidth="4" strokeLinecap="round" />
      <path d="M92 118 l-9 -9 a6 6 0 0 1 9 -8 a6 6 0 0 1 9 8 z" fill="#f07ba0" />
    </>
  ),

  // Pet Care
  paw: (
    <>
      <g fill="#a8662c">
        <circle cx="72" cy="66" r="9" />
        <circle cx="92" cy="56" r="10" />
        <circle cx="114" cy="60" r="9" />
        <circle cx="132" cy="68" r="8" />
      </g>
      <path d="M46 72 H154 L170 122 q2 10 -8 10 H38 q-10 0 -8 -10 z" fill="#d8342b" />
      <ellipse cx="100" cy="74" rx="54" ry="8" fill="#a3241d" />
      <g fill={WHITE}>
        <ellipse cx="100" cy="114" rx="13" ry="10" />
        <circle cx="82" cy="102" r="5" />
        <circle cx="94" cy="95" r="5" />
        <circle cx="107" cy="95" r="5" />
        <circle cx="118" cy="102" r="5" />
      </g>
    </>
  ),

  // Personal Care
  shampoo: (
    <>
      <path d="M86 10 H116 q8 0 8 8 H106 v14 H94 V18 H86 z" fill="#6b4aa0" />
      <rect x="82" y="32" width="36" height="12" rx="3" fill="#6b4aa0" />
      <path d="M80 44 H120 Q136 52 136 70 V126 q0 12 -12 12 H76 q-12 0 -12 -12 V70 Q64 52 80 44 z" fill="#1fa39a" />
      <rect x="70" y="72" width="60" height="46" rx="6" fill={WHITE} />
      <Label x={100} y={90} text="HAIR" colour="#127a73" />
      <path d="M84 104 q8 -8 16 0 t16 0" fill="none" stroke="#1fa39a" strokeWidth="4" strokeLinecap="round" />
    </>
  ),

  // Kitchen & Dining
  pan: (
    <>
      <rect x="126" y="66" width="68" height="14" rx="7" fill="#7a5230" />
      <ellipse cx="78" cy="82" rx="68" ry="42" fill="#2f3a36" />
      <ellipse cx="78" cy="78" rx="57" ry="33" fill="#55635d" />
      <path d="M44 78 q4 -22 28 -20 q16 -8 28 6 q20 6 10 22 q-10 16 -30 10 q-34 6 -36 -18 z" fill={WHITE} />
      <circle cx="78" cy="78" r="11" fill="#f6b92c" />
    </>
  ),

  // Paper & Party
  tissue: (
    <>
      <path d="M76 62 Q70 30 92 22 Q100 36 112 18 Q134 34 124 62 z" fill={WHITE} stroke={LINE} strokeWidth="2" />
      <path d="M36 60 H164 V128 q0 8 -8 8 H44 q-8 0 -8 -8 z" fill="#6fb7e6" />
      <ellipse cx="100" cy="62" rx="36" ry="6" fill="#2f6fc0" />
      <g fill={WHITE} opacity="0.85">
        <circle cx="60" cy="96" r="7" />
        <circle cx="86" cy="112" r="7" />
        <circle cx="114" cy="92" r="7" />
        <circle cx="140" cy="112" r="7" />
      </g>
    </>
  ),

  // Puja & Festival
  diya: (
    <>
      <path d="M100 10 Q124 42 100 66 Q76 42 100 10 z" fill="#f58a1f" />
      <path d="M100 32 Q111 48 100 62 Q89 48 100 32 z" fill="#ffe27a" />
      <path d="M28 72 Q100 86 172 72 Q164 122 122 124 H78 Q36 122 28 72 z" fill="#b0522c" />
      <path d="M28 72 Q100 58 172 72 Q100 86 28 72 z" fill="#8a3a1c" />
      <path d="M62 104 q8 -10 16 0 t16 0 t16 0 t16 0 t12 0" fill="none" stroke="#ffd25e" strokeWidth="5" strokeLinecap="round" />
      <rect x="76" y="122" width="48" height="12" rx="4" fill="#8a3a1c" />
    </>
  ),

  // The drawing for everything that we do not know
  basket: (
    <>
      <path d="M56 70 C56 14 144 14 144 70" fill="none" stroke="#a8662c" strokeWidth="8" />
      <path d="M36 70 H164 L150 126 q-2 8 -10 8 H60 q-8 0 -10 -8 z" fill="#c98540" />
      <path d="M42 90 H158 M47 110 H153 M76 72 L82 132 M100 72 V132 M124 72 L118 132" stroke="#a8662c" strokeWidth="4" />
      <rect x="30" y="62" width="140" height="14" rx="7" fill="#a8662c" />
    </>
  ),
};

/** For a category, we put some of the drawings above next to each other. The last one is in front. */
const CATEGORY_DRAWINGS = {
  "Fruits & Vegetables": (
    <>
      <Small name="broccoli" x={62} y={50} size={0.68} />
      <Small name="carrot" x={136} y={48} size={0.7} />
      <Small name="tomato" x={62} y={100} size={0.62} />
      <Small name="banana" x={134} y={102} size={0.68} />
    </>
  ),
  "Dairy & Eggs": (
    <>
      <Small name="milk" x={104} y={62} size={0.88} />
      <Small name="cheese" x={56} y={104} size={0.62} />
      <Small name="egg" x={146} y={108} size={0.6} />
    </>
  ),
  "Bakery": (
    <>
      <Small name="bread" x={100} y={56} size={0.85} />
      <Small name="roll" x={104} y={108} size={0.62} />
    </>
  ),
  "Meat & Seafood": (
    <>
      <Small name="chicken" x={100} y={46} size={0.78} />
      <Small name="fish" x={100} y={106} size={0.74} />
    </>
  ),
  "Pantry & Staples": (
    <>
      <Small name="oil" x={134} y={66} size={0.92} />
      <Small name="rice" x={76} y={80} size={0.86} />
    </>
  ),
  "Snacks & Chocolates": (
    <>
      <Small name="chocolate" x={136} y={68} size={0.76} />
      <Small name="chips" x={76} y={76} size={0.9} />
    </>
  ),
  "Beverages": (
    <>
      <Small name="cola" x={74} y={72} size={0.96} />
      <Small name="juice" x={128} y={78} size={0.88} />
    </>
  ),
  "Household Essentials": (
    <>
      <Small name="laundry" x={72} y={74} size={0.92} />
      <Small name="soap" x={134} y={80} size={0.8} />
    </>
  ),
  "Frozen Food": <Small name="peas" x={100} y={75} size={1} />,
  "Breakfast & Cereals": <Small name="cereal" x={100} y={75} size={1} />,
  "Spices & Masala": <Small name="masala" x={100} y={75} size={1} />,
  "Pulses & Beans": <Small name="dal" x={100} y={75} size={1} />,
  "Flour & Sugar": <Small name="flour" x={100} y={75} size={1} />,
  "Noodles & Pasta": <Small name="noodle" x={100} y={75} size={1} />,
  "Sauces & Spreads": <Small name="sauce" x={100} y={75} size={1} />,
  "Pickles & Chutneys": <Small name="pickle" x={100} y={75} size={1} />,
  "Biscuits & Cookies": <Small name="cookie" x={100} y={75} size={1} />,
  "Indian Sweets": <Small name="laddu" x={100} y={75} size={1} />,
  "Tea & Coffee": <Small name="tea" x={100} y={75} size={1} />,
  "Dry Fruits & Seeds": <Small name="almond" x={100} y={75} size={1} />,
  "Ready to Eat": <Small name="meal" x={100} y={75} size={1} />,
  "Ice Cream & Desserts": <Small name="cone" x={100} y={75} size={1} />,
  "Baby Care": <Small name="feeder" x={100} y={75} size={1} />,
  "Pet Care": <Small name="paw" x={100} y={75} size={1} />,
  "Personal Care": <Small name="shampoo" x={100} y={75} size={1} />,
  "Kitchen & Dining": <Small name="pan" x={100} y={75} size={1} />,
  "Paper & Party": <Small name="tissue" x={100} y={75} size={1} />,
  "Puja & Festival": <Small name="diya" x={100} y={75} size={1} />,
};

/**
 * Finds the best drawing: first by a word in the product name, then by the category.
 * @param {string | undefined} name for example "Fresh Bananas"
 * @param {string | undefined} category for example "Bakery"
 */
export function findDrawing(name = "", category = "") {
  return DRAWINGS[findDrawingKey(name)] ?? CATEGORY_DRAWINGS[category] ?? DRAWINGS.basket;
}

/**
 * "Fresh Bananas" -> "banana". Undefined if we have no drawing.
 * "Orange Juice" has two of our words. In English the last word says what it is, so we take "juice".
 */
export function findDrawingKey(name) {
  const words = name.toLowerCase().split(/[^a-z]+/);
  const keys = words.map((word) => Object.keys(DRAWINGS).find((key) => [key, `${key}s`, `${key}es`].includes(word)));
  return keys.findLast((key) => key !== undefined);
}

/** One of our drawings, smaller. x and y are the middle of it. Everything must be inside an <svg>. */
export function Small({ name, x, y, size }) {
  return <g transform={`translate(${x} ${y}) scale(${size}) translate(-100 -75)`}>{DRAWINGS[name]}</g>;
}

/** The word on a bottle or a box. */
function Label({ x, y, text, colour }) {
  return (
    <text x={x} y={y} fill={colour} fontSize="13" fontWeight="800" textAnchor="middle">
      {text}
    </text>
  );
}
