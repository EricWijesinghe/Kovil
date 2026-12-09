import type { ReactNode } from "react";
import { Icon } from "./Icon";

/** Prototype `.main`: 60px white top bar (20px title, bell on the right) over a 22/28px body. */
export function PageFrame({ title, tools, children }: { readonly title: string; readonly tools?: ReactNode; readonly children: ReactNode }) {
  return (
    <div className="flex min-w-0 flex-col">
      <header className="flex h-[60px] flex-none items-center justify-between border-b border-rule bg-canvas px-7">
        <h1 className="m-0 text-xl font-bold">{title}</h1>
        <div className="flex items-center gap-3">
          {tools}
          <span className="relative">
            <Icon name="bell" size={20} />
            <i className="absolute top-0 right-0 size-[7px] rounded-full bg-brand" />
          </span>
        </div>
      </header>
      <div className="min-w-0 flex-1 overflow-y-auto px-7 pt-[22px] pb-10">{children}</div>
    </div>
  );
}
