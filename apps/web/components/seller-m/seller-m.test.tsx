// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ConfirmOrderButton } from "./ConfirmOrderButton";
import { NumberCard } from "./NumberCard";

afterEach(cleanup);

describe("NumberCard", () => {
  it("renders zero as a gray card with a zero value", () => {
    const { container } = render(
      <NumberCard label="New orders" value={0} tone="action" href="/en/seller/orders" unavailableLabel="n/a" />,
    );
    expect(container.querySelector(".k-seller-card")?.classList.contains("is-zero")).toBe(true);
    expect(screen.getByTestId("card-value").textContent).toBe("0");
  });

  it("keeps non-zero action numbers without the gray state", () => {
    const { container } = render(
      <NumberCard label="New orders" value={28} tone="action" href="/en/seller/orders" unavailableLabel="n/a" />,
    );
    expect(container.querySelector(".k-seller-card")?.classList.contains("is-zero")).toBe(false);
    expect(container.querySelector(".k-seller-card-action")).not.toBeNull();
    expect(screen.getByTestId("card-value").textContent).toBe("28");
  });

  it("shows a dash, not zero, when the count is not wired yet", () => {
    render(<NumberCard label="Chats" value={null} href="/en/seller" unavailableLabel="Not available yet" />);
    expect(screen.getByTestId("card-value").textContent).toBe("—");
    expect(screen.getByRole("link", { name: "Chats: Not available yet" })).toBeTruthy();
  });

  it("renders a card without a list screen as plain text, not a link", () => {
    render(<NumberCard label="Claims" value={2} tone="action" unavailableLabel="Not available yet" />);
    expect(screen.queryByRole("link")).toBeNull();
    expect(screen.getByLabelText("Claims: 2")).toBeTruthy();
  });
});

describe("ConfirmOrderButton", () => {
  it("is disabled when no order is selected", () => {
    render(<ConfirmOrderButton locale="en" orderIds={[]} onConfirmed={() => {}} confirm={vi.fn()} />);
    expect((screen.getByRole("button", { name: "Confirm order (0)" }) as HTMLButtonElement).disabled).toBe(true);
  });

  it("confirms each selected order and reports the confirmed ids", async () => {
    const confirm = vi.fn().mockResolvedValue({});
    const onConfirmed = vi.fn();
    render(<ConfirmOrderButton locale="en" orderIds={["a", "b"]} onConfirmed={onConfirmed} confirm={confirm} />);

    fireEvent.click(screen.getByRole("button", { name: "Confirm order (2)" }));

    await waitFor(() => expect(onConfirmed).toHaveBeenCalledWith(["a", "b"]));
    expect(confirm.mock.calls.map((c) => c[0])).toEqual(["a", "b"]);
  });

  it("shows an error and reports only the orders that succeeded when one fails", async () => {
    const confirm = vi.fn().mockResolvedValueOnce({}).mockRejectedValueOnce(new Error("HTTP 409"));
    const onConfirmed = vi.fn();
    render(<ConfirmOrderButton locale="en" orderIds={["a", "b"]} onConfirmed={onConfirmed} confirm={confirm} />);

    fireEvent.click(screen.getByRole("button", { name: "Confirm order (2)" }));

    await waitFor(() => expect(screen.getByRole("alert").textContent).toContain("Could not confirm"));
    expect(onConfirmed).toHaveBeenCalledWith(["a"]);
  });
});
