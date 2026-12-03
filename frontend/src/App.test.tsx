import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import App from "./App";

function jsonResponse(body: unknown): Response {
  return {
    ok: true,
    status: 200,
    json: async () => body,
  } as Response;
}

describe("Wattline tabs", () => {
  beforeEach(() => {
    window.localStorage.setItem("wattline.owner-id", "20000000-0000-4000-8000-000000000001");
    vi.stubGlobal("fetch", vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      if (url.endsWith("/energy-mix")) return jsonResponse({ days: [null, null, null] });
      if (url.endsWith("/chargers")) return jsonResponse([]);
      if (url.endsWith("/reservations")) return jsonResponse([]);
      return jsonResponse({});
    }));
  });

  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
    window.localStorage.clear();
  });

  it("opens each of the three task views from the tab bar", async () => {
    const user = userEvent.setup();
    render(<App />);

    expect(await screen.findByRole("heading", { name: "Where the electricity comes from" })).toBeInTheDocument();

    await user.click(screen.getByRole("tab", { name: "Cleanest window" }));
    expect(screen.getByRole("heading", { name: "Find a cleaner time to plug in" })).toBeInTheDocument();

    await user.click(screen.getByRole("tab", { name: "Reservations" }));
    expect(await screen.findByRole("heading", { name: "Reserve a charger" })).toBeInTheDocument();
    expect(screen.getByText("No reservations yet. Create one when you’re ready to charge.")).toBeInTheDocument();
  });
});
