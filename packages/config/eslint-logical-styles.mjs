// RTL gate (ADR-029, T04-04): apps use logical style props (start/end, marginStart, paddingEnd), never physical left/right.
const PHYSICAL_KEY = "^((margin|padding|border)(Left|Right)|border(Top|Bottom)(Left|Right)Radius)$";
const EDGE_KEY = "^(left|right)$";
const keyIs = (re) => `:matches(Property[key.name=/${re}/], Property[key.value=/${re}/])`;
const STYLE_CONTEXT = ':matches(JSXAttribute[name.name="style"], CallExpression[callee.object.name="StyleSheet"][callee.property.name="create"])';

const MESSAGE = "Physical left/right style is banned in apps (ADR-029 RTL). Use logical props: start/end, marginStart, paddingEnd, borderStartWidth.";

/** Flat-config entry: `...logicalStyles` in an app's eslint.config.mjs. */
export default [
  {
    files: ["**/*.{ts,tsx,js,jsx}"],
    rules: {
      "no-restricted-syntax": [
        "error",
        { selector: keyIs(PHYSICAL_KEY), message: MESSAGE },
        { selector: `${STYLE_CONTEXT} ${keyIs(EDGE_KEY)}`, message: MESSAGE },
        { selector: 'Property[key.name="textAlign"] > Literal[value=/^(left|right)$/]', message: MESSAGE },
      ],
    },
  },
];
