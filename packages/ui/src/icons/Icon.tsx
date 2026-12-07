import { memo } from "react";
import Svg, { Path } from "react-native-svg";
import { ICON_GRID, ICON_PATHS, ICON_STROKE, type IconName } from "./paths";

export interface IconProps {
  readonly name: IconName;
  readonly size?: number;
  readonly color: string;
  /** Solid variant: closed shapes are filled, the rest keep the stroke. */
  readonly filled?: boolean;
  /** Accessible name. Omit for decorative icons (the parent control carries the label). */
  readonly label?: string;
}

/** Static outline/filled glyph. Stroke scales with `size` so the 2 px rule holds at 24 pt. */
export const Icon = memo(function Icon({ name, size = 24, color, filled = false, label }: IconProps) {
  const geometry = ICON_PATHS[name];
  const solidMode = filled && geometry.fillable;
  return (
    <Svg
      width={size}
      height={size}
      viewBox={`0 0 ${ICON_GRID} ${ICON_GRID}`}
      accessible={label !== undefined}
      {...(label === undefined ? {} : { accessibilityLabel: label, accessibilityRole: "image" as const })}
    >
      {geometry.d.map((d) => (
        <Path
          key={d}
          d={d}
          fill={solidMode && d.includes("z") ? color : "none"}
          stroke={color}
          strokeWidth={ICON_STROKE}
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      ))}
    </Svg>
  );
});
