import { describe, expect, it } from "vitest";
import { formatPercent, formatUkDateTime, ukLocalDateTimeToIso } from "./format";

describe("UK time and percentage formatting", () => {
  it("converts UK wall time using the winter UTC offset", () => {
    expect(ukLocalDateTimeToIso("2027-01-10T10:00")).toBe("2027-01-10T10:00:00.000Z");
  });

  it("converts UK wall time using the summer UTC offset", () => {
    expect(ukLocalDateTimeToIso("2027-06-10T10:00")).toBe("2027-06-10T09:00:00.000Z");
  });

  it("rejects a local time skipped by the spring clock change", () => {
    expect(() => ukLocalDateTimeToIso("2027-03-28T01:30")).toThrow(/clocks change/i);
  });

  it("formats API timestamps in UK local time and percentages readably", () => {
    expect(formatUkDateTime("2027-06-10T09:00:00Z")).toContain("10:00");
    expect(formatPercent(62.47)).toBe("62.5%");
  });
});
