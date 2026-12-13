import { createContext, type ReactNode } from "react";

/** Shell-owned top-bar tools (the bell); PageTitle renders them at the right of every page header. */
export const TopBarTools = createContext<ReactNode>(null);
