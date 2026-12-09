import { useEffect, useState } from "react";
import { useSession } from "../session/SessionProvider";
import { fetchMySize } from "./mySize";

/** The member's survey size, loaded once per session token. Null until known. */
export function useMySize(): string | null {
  const { token } = useSession();
  const [size, setSize] = useState<string | null>(null);
  useEffect(() => {
    let live = true;
    void fetchMySize(token).then((s) => live && setSize(s));
    return () => {
      live = false;
    };
  }, [token]);
  return size;
}
