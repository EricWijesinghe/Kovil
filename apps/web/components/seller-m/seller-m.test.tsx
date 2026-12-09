// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { ConfirmOrderButton } from "./ConfirmOrderButton";
import { NumberCard } from "./NumberCard";
import { OrderRow } from "./OrderRow";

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
});

describe("ConfirmOrderButton", () => {
  it("is disabled when no order is selected", () => {
    render(<ConfirmOrderButton locale="en" orderIds={[]} onConfirmed={() => {}} confirm={vi.fn()} />);
    expect((screen.getByRole("button", { name: /^Confirm order/ }) as HTMLButtonElement).disabled).toBe(true);
  });

  it("confirms each selected order and reports the confirmed ids", async () => {
    const confirm = vi.fn().mockResolvedValue({});
    const onConfirmed = vi.fn();
    render(<ConfirmOrderButton locale="en" orderIds={["a", "b"]} onConfirmed={onConfirmed} confirm={confirm} />);

    expect(screen.getByRole("button", { name: "Confirm order (2)" })).toBeTruthy();
    fireEvent.click(screen.getByRole("button", { name: "Confirm order (2)" }));

    await waitFor(() => expect(onConfirmed).toHaveBeenCalledWith(["a", "b"]));
    expect(confirm.mock.calls.map((c) => c[0])).toEqual(["a", "b"]);
  });

  it("shows an error and reports only the orders that succeeded when one fails", async () => {
    const confirm = vi.fn().mockResolvedValueOnce({}).mockRejectedValueOnce(new Error("HTTP 409"));
    const onConfirmed = vi.fn();
    render(<ConfirmOrderButton locale="en" orderIds={["a", "b"]} onConfirmed={onConfirmed} confirm={confirm} />);

    fireEvent.click(screen.getByRole("button", { name: /^Confirm order/ }));

    await waitFor(() => expect(screen.getByRole("alert").textContent).toContain("Could not confirm"));
    expect(onConfirmed).toHaveBeenCalledWith(["a"]);
  });
});

describe("OrderRow", () => {
  const base = { id: "11111111-1", status: "PREPARING" as const, subtotalKrw: 64400, items: [], shipment: null };

  it("shows the dispatch deadline for an unshipped order", () => {
    render(
      <ul>
        <OrderRow locale="en" order={{ ...base, dueAt: "2026-12-10T09:00:00Z" }} />
      </ul>,
    );
    expect(screen.getByText(/^Ship by /)).toBeTruthy();
  });

  it("hides the deadline once tracking is entered", () => {
    render(
      <ul>
        <OrderRow
          locale="en"
          order={{ ...base, dueAt: "2026-12-10T09:00:00Z", shipment: { carrierCode: "CJ", trackingNo: "1", shippedAt: "2026-12-09T00:00:00Z" } }}
        />
      </ul>,
    );
    expect(screen.queryByText(/^Ship by /)).toBeNull();
  });
});
