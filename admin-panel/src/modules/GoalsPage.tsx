import React, { useEffect, useState } from "react";
import { Compass, Save, RefreshCw, Code2, Eye } from "lucide-react";
import { doc, getDoc, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { GoalCatalog, GoalCardItem } from "../lib/types";
import {
  Badge,
  Button,
  Card,
  Field,
  Input,
  SectionHeader,
  Switch,
  Textarea,
} from "../components/ui";

const DEFAULT_CATALOG: GoalCatalog = {
  schemaVersion: 1,
  updatedAt: new Date().toISOString(),
  featuresConfig: {
    enableLocationPrompt: false,
    enableNotificationPrompt: true,
    enableTruecallerSheet: false,
    popularExamLimit: 6,
    defaultCountryIso: "IN",
    defaultDialCode: "+91",
  },
  popularExams: [],
  allExams: [],
  otherOfferings: [],
  drillNodes: [],
};

export const GoalsPage: React.FC = () => {
  const { toast } = useAdmin();
  const [catalog, setCatalog] = useState<GoalCatalog>(DEFAULT_CATALOG);
  const [rawJson, setRawJson] = useState("");
  const [mode, setMode] = useState<"visual" | "json">("visual");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const loadCatalog = async () => {
    setLoading(true);
    try {
      const db = requireDb();
      const snap = await getDoc(doc(db, "goal_catalog", "main"));
      const data: GoalCatalog = snap.exists()
        ? { ...DEFAULT_CATALOG, ...(snap.data() as Partial<GoalCatalog>) }
        : DEFAULT_CATALOG;
      setCatalog(data);
      setRawJson(JSON.stringify(data, null, 2));
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load goal_catalog/main", "error");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadCatalog();
  }, []);

  const toggleGoalCard = (
    listKey: "popularExams" | "allExams" | "otherOfferings",
    id: string
  ) => {
    const updatedList = (catalog[listKey] || []).map((item) =>
      item.id === id ? { ...item, isEnabled: !item.isEnabled } : item
    );
    const next = { ...catalog, [listKey]: updatedList };
    setCatalog(next);
    setRawJson(JSON.stringify(next, null, 2));
  };

  const handleSave = async () => {
    let payload: GoalCatalog;
    if (mode === "json") {
      try {
        const parsed = JSON.parse(rawJson);
        if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
          throw new Error("Goal catalog JSON must be an object.");
        }
        payload = {
          ...DEFAULT_CATALOG,
          ...parsed,
          updatedAt: new Date().toISOString(),
        };
      } catch (err) {
        toast(err instanceof Error ? err.message : "Invalid JSON", "error");
        return;
      }
    } else {
      payload = { ...catalog, updatedAt: new Date().toISOString() };
    }

    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(doc(db, "goal_catalog", "main"), payload, { merge: true });
      setCatalog(payload);
      setRawJson(JSON.stringify(payload, null, 2));
      toast("Goal catalog saved to goal_catalog/main!");
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save goal catalog", "error");
    } finally {
      setSaving(false);
    }
  };

  const renderCardGroup = (
    title: string,
    listKey: "popularExams" | "allExams" | "otherOfferings",
    items: GoalCardItem[]
  ) => (
    <Card className="space-y-3">
      <div className="flex items-center justify-between">
        <h3 className="text-base font-extrabold text-ink">{title}</h3>
        <Badge tone="neutral">{items.length} items</Badge>
      </div>
      {items.length === 0 ? (
        <p className="text-xs text-muted">
          No entries yet. Use Raw JSON mode to paste or add exam cards and drill nodes.
        </p>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {items.map((item) => (
            <div
              key={item.id}
              className="flex items-center justify-between gap-3 p-3 rounded-input border border-border bg-canvas"
            >
              <div className="min-w-0">
                <p className="text-sm font-extrabold text-ink truncate">{item.title}</p>
                <p className="text-xs text-muted truncate">
                  {item.shortLabel} • {item.categoryGroup}
                </p>
              </div>
              <Switch
                checked={!!item.isEnabled}
                onChange={() => toggleGoalCard(listKey, item.id)}
              />
            </div>
          ))}
        </div>
      )}
    </Card>
  );

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Goal Catalog & Onboarding"
        subtitle="Control exam picker cards, onboarding feature flags, and full drill-down tree in goal_catalog/main."
        action={
          <>
            <Button variant="secondary" onClick={loadCatalog} loading={loading}>
              <RefreshCw className="w-4 h-4" /> Reload
            </Button>
            <Button variant="primary" onClick={handleSave} loading={saving}>
              <Save className="w-4 h-4" /> Save Catalog
            </Button>
          </>
        }
      />

      <div className="flex items-center gap-2">
        <button
          onClick={() => {
            if (mode === "json") {
              try {
                const parsed = JSON.parse(rawJson);
                setCatalog({ ...DEFAULT_CATALOG, ...parsed });
              } catch {
                toast("Fix invalid JSON before switching to visual mode.", "error");
                return;
              }
            }
            setMode("visual");
          }}
          className={`inline-flex items-center gap-1.5 h-10 px-4 rounded-input text-xs font-extrabold border ${
            mode === "visual"
              ? "bg-ink text-card border-ink"
              : "bg-card text-slate border-border-strong hover:bg-well"
          }`}
        >
          <Eye className="w-3.5 h-3.5" /> Visual Controls
        </button>
        <button
          onClick={() => {
            setRawJson(JSON.stringify(catalog, null, 2));
            setMode("json");
          }}
          className={`inline-flex items-center gap-1.5 h-10 px-4 rounded-input text-xs font-extrabold border ${
            mode === "json"
              ? "bg-ink text-card border-ink"
              : "bg-card text-slate border-border-strong hover:bg-well"
          }`}
        >
          <Code2 className="w-3.5 h-3.5" /> Raw JSON Power Editor
        </button>
      </div>

      {loading ? (
        <Card className="py-10 text-center text-sm text-muted">Loading goal catalog…</Card>
      ) : mode === "visual" ? (
        <div className="space-y-4">
          <Card className="space-y-4">
            <div className="flex items-center gap-2.5">
              <Compass className="w-5 h-5 text-brand" />
              <h2 className="text-base font-extrabold text-ink">Onboarding Feature Flags</h2>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Switch
                checked={catalog.featuresConfig.enableLocationPrompt}
                onChange={(v) =>
                  setCatalog({
                    ...catalog,
                    featuresConfig: { ...catalog.featuresConfig, enableLocationPrompt: v },
                  })
                }
                label="Location Prompt"
                description="Ask student city during onboarding"
              />
              <Switch
                checked={catalog.featuresConfig.enableNotificationPrompt}
                onChange={(v) =>
                  setCatalog({
                    ...catalog,
                    featuresConfig: { ...catalog.featuresConfig, enableNotificationPrompt: v },
                  })
                }
                label="Notification Prompt"
                description="Show permission sheet after sign-in"
              />
              <Switch
                checked={catalog.featuresConfig.enableTruecallerSheet}
                onChange={(v) =>
                  setCatalog({
                    ...catalog,
                    featuresConfig: { ...catalog.featuresConfig, enableTruecallerSheet: v },
                  })
                }
                label="Quick Phone Sheet"
                description="Prompt phone verification sheet"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 pt-2">
              <Field label="Popular Exam Limit">
                <Input
                  type="number"
                  min={1}
                  max={24}
                  value={catalog.featuresConfig.popularExamLimit}
                  onChange={(e) =>
                    setCatalog({
                      ...catalog,
                      featuresConfig: {
                        ...catalog.featuresConfig,
                        popularExamLimit: Number(e.target.value) || 6,
                      },
                    })
                  }
                />
              </Field>
              <Field label="Default Country ISO">
                <Input
                  value={catalog.featuresConfig.defaultCountryIso}
                  onChange={(e) =>
                    setCatalog({
                      ...catalog,
                      featuresConfig: {
                        ...catalog.featuresConfig,
                        defaultCountryIso: e.target.value.toUpperCase(),
                      },
                    })
                  }
                />
              </Field>
              <Field label="Default Dial Code">
                <Input
                  value={catalog.featuresConfig.defaultDialCode}
                  onChange={(e) =>
                    setCatalog({
                      ...catalog,
                      featuresConfig: {
                        ...catalog.featuresConfig,
                        defaultDialCode: e.target.value,
                      },
                    })
                  }
                />
              </Field>
            </div>
          </Card>

          {renderCardGroup("Popular Exams", "popularExams", catalog.popularExams || [])}
          {renderCardGroup("All Exams", "allExams", catalog.allExams || [])}
          {renderCardGroup("Other Offerings", "otherOfferings", catalog.otherOfferings || [])}

          <Card className="flex items-center justify-between">
            <div>
              <p className="text-sm font-extrabold text-ink">
                Drill-down Nodes ({(catalog.drillNodes || []).length})
              </p>
              <p className="text-xs text-muted">
                Switch to Raw JSON Power Editor to edit full exam hierarchy paths.
              </p>
            </div>
            <Button variant="secondary" size="sm" onClick={() => setMode("json")}>
              <Code2 className="w-3.5 h-3.5" /> Open JSON Editor
            </Button>
          </Card>
        </div>
      ) : (
        <Card className="space-y-3">
          <p className="text-xs text-muted">
            Validated against JSON syntax before saving to <code className="font-mono font-bold">goal_catalog/main</code>.
          </p>
          <Textarea
            rows={26}
            value={rawJson}
            onChange={(e) => setRawJson(e.target.value)}
            className="font-mono text-xs leading-relaxed"
          />
        </Card>
      )}
    </div>
  );
};
