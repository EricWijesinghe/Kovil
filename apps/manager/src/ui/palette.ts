import { color } from "@kovil/ui";

/**
 * Admin palette from the company prototype (app.css, PC admin): dark sidebar #1F1F1F becomes the mobile app bar,
 * red ADMIN chip, pink count badges and KPI accents. Content stays white; no glass, blur or shadow.
 */
export const admin = {
  bar: "#1F1F1F",
  barText: "#FFFFFF",
  barDim: "#BBBBBB",
  chip: "#F04438",
  red: "#D92D20",
  redBorder: "#FDA29B",
  redWash: "#FEF3F2",
  pinkFigure: color.brand.textLarge,
  amberFigure: color.warning.text,
  amberWash: "#FFFAEB",
  green: "#12B76A",
  blue: "#2E90FA",
  grayDot: "#BBBBBB",
  paper: color.light.paper,
} as const;
