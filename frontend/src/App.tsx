import { useRef, useState, type KeyboardEvent } from "react";
import CleanestPeriodTab from "./tabs/CleanestPeriodTab";
import EnergyMixTab from "./tabs/EnergyMixTab";
import ReservationsTab from "./tabs/ReservationsTab";

const tabs = [
  { id: "mix", label: "Energy mix" },
  { id: "window", label: "Cleanest window" },
  { id: "reservations", label: "Reservations" },
] as const;

type TabId = (typeof tabs)[number]["id"];

const pageCopy: Record<TabId, { title: string; summary: string }> = {
  mix: {
    title: "Energy mix",
    summary: "See how much of Great Britain’s electricity comes from cleaner sources.",
  },
  window: {
    title: "Cleanest window",
    summary: "Find the cleanest forecast window for the time your car needs to charge.",
  },
  reservations: {
    title: "Reservations",
    summary: "Choose a charger, book a time, and manage your upcoming sessions.",
  },
};

export default function App() {
  const [activeTab, setActiveTab] = useState<TabId>("mix");
  const tabRefs = useRef<Array<HTMLButtonElement | null>>([]);

  function focusTab(index: number) {
    const nextIndex = (index + tabs.length) % tabs.length;
    const nextTab = tabs[nextIndex];
    setActiveTab(nextTab.id);
    tabRefs.current[nextIndex]?.focus();
  }

  function handleTabKeyDown(event: KeyboardEvent<HTMLButtonElement>, index: number) {
    if (event.key === "ArrowRight") {
      event.preventDefault();
      focusTab(index + 1);
    } else if (event.key === "ArrowLeft") {
      event.preventDefault();
      focusTab(index - 1);
    } else if (event.key === "Home") {
      event.preventDefault();
      focusTab(0);
    } else if (event.key === "End") {
      event.preventDefault();
      focusTab(tabs.length - 1);
    }
  }

  const copy = pageCopy[activeTab];

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="brand" aria-label="Wattline, energy and charging planner">
          <span className="brand-mark" aria-hidden="true">W</span>
          <span>
            <span className="brand-name">Wattline</span>
            <span className="brand-caption">GB energy / charge planning</span>
          </span>
        </div>

        <nav className="primary-tabs" role="tablist" aria-label="Wattline tools">
          {tabs.map((tab, index) => (
            <button
              key={tab.id}
              ref={(element) => { tabRefs.current[index] = element; }}
              id={`tab-${tab.id}`}
              className="tab-button"
              type="button"
              role="tab"
              aria-selected={activeTab === tab.id}
              aria-controls="wattline-panel"
              tabIndex={activeTab === tab.id ? 0 : -1}
              onClick={() => setActiveTab(tab.id)}
              onKeyDown={(event) => handleTabKeyDown(event, index)}
            >
              {tab.label}
            </button>
          ))}
        </nav>

        <div className="header-note">
          <span className="status-mark" aria-hidden="true" />
          <span>UK grid / 30 min data</span>
        </div>
      </header>

      <main className="main-content">
        <section className="page-intro" aria-labelledby="page-title">
          <div>
            <p className="eyebrow">GB FORECAST / EUROPE–LONDON</p>
            <h1 id="page-title">{copy.title}</h1>
          </div>
          <p className="page-summary">{copy.summary}</p>
        </section>

        <div
          id="wattline-panel"
          className="view-content"
          role="tabpanel"
          aria-labelledby={`tab-${activeTab}`}
          tabIndex={0}
        >
          {activeTab === "mix" && <EnergyMixTab />}
          {activeTab === "window" && <CleanestPeriodTab />}
          {activeTab === "reservations" && <ReservationsTab />}
        </div>
      </main>

      <footer className="app-footer">
        <span>Forecast source: Carbon Intensity API</span>
        <span>All displayed reservation times use UK local time.</span>
      </footer>
    </div>
  );
}
