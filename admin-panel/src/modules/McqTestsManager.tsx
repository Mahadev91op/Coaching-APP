import React, { useEffect, useState } from "react";
import {
  Plus,
  Edit3,
  Trash2,
  Upload,
  Download,
  CheckCircle2,
  AlertCircle,
  ClipboardList,
  ArrowLeft,
} from "lucide-react";
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  setDoc,
  updateDoc,
  writeBatch,
} from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import type { BatchItem, McqQuestion, SubjectNode, TestPaper } from "../lib/types";
import {
  downloadTextFile,
  parseMcqCsv,
  parseMcqJson,
  slugifyId,
  type ParsedMcqRow,
} from "../lib/utils";
import { useAdmin } from "../lib/auth";
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Drawer,
  EmptyState,
  Field,
  Input,
  Select,
  SkeletonRows,
  Switch,
  Textarea,
} from "../components/ui";

const SAMPLE_JSON = JSON.stringify(
  [
    {
      questionHi: "हड़प्पा सभ्यता का कौन-सा स्थल अपने गोदीवाड़ा के लिए प्रसिद्ध है?",
      questionEn: "Which site of the Harappan Civilization is famous for its dockyard?",
      optionsHi: ["मोहनजोदड़ो", "लोथल", "कालीबंगन", "हड़प्पा"],
      optionsEn: ["Mohenjodaro", "Lothal", "Kalibangan", "Harappa"],
      correctIndex: 1,
      explanationHi: "गुजरात में स्थित लोथल में पक्की ईंटों का गोदीवाड़ा था।",
      explanationEn: "Lothal in Gujarat had a brick-built tidal dockyard.",
      subjectTag: "History",
    },
  ],
  null,
  2
);

const SAMPLE_CSV = `questionHi,questionEn,optionA_Hi,optionB_Hi,optionC_Hi,optionD_Hi,optionA_En,optionB_En,optionC_En,optionD_En,correctIndex,explanationHi,explanationEn,subjectTag
"1921 में हड़प्पा की खोज किसने की?","Who discovered Harappa in 1921?","राखालदास बनर्जी","दयाराम साहनी","जॉन मार्शल","व्हीलर","R.D. Banerji","Daya Ram Sahni","John Marshall","Wheeler",1,"दयाराम साहनी ने 1921 में हड़प्पा की खोज की।","Daya Ram Sahni excavated Harappa in 1921.","History"`;

export const McqTestsManager: React.FC<{
  batch: BatchItem;
  subjects: SubjectNode[];
}> = ({ batch, subjects }) => {
  const { toast } = useAdmin();
  const [tests, setTests] = useState<TestPaper[]>([]);
  const [loading, setLoading] = useState(true);
  const [selectedTest, setSelectedTest] = useState<TestPaper | null>(null);
  const [questions, setQuestions] = useState<McqQuestion[]>([]);
  const [loadingQs, setLoadingQs] = useState(false);

  const [paperDrawer, setPaperDrawer] = useState<Partial<TestPaper> | null>(null);
  const [qDrawer, setQDrawer] = useState<Partial<McqQuestion> | null>(null);
  const [importOpen, setImportOpen] = useState(false);
  const [importFormat, setImportFormat] = useState<"json" | "csv">("json");
  const [importRaw, setImportRaw] = useState("");
  const [previewRows, setPreviewRows] = useState<ParsedMcqRow[]>([]);
  const [importError, setImportError] = useState("");
  const [saving, setSaving] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<{ label: string; run: () => Promise<void> } | null>(null);

  const loadTests = async () => {
    setLoading(true);
    try {
      const snap = await getDocs(collection(requireDb(), "batches", batch.id, "tests"));
      const list = snap.docs
        .map((d) => ({ ...(d.data() as TestPaper), id: d.id, batchId: batch.id }))
        .sort(
          (a, b) =>
            (Number(a.orderIndex) || 0) - (Number(b.orderIndex) || 0) ||
            (a.title || "").localeCompare(b.title || "")
        );
      setTests(list);
      if (selectedTest) {
        setSelectedTest(list.find((t) => t.id === selectedTest.id) || null);
      }
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load tests", "error");
    } finally {
      setLoading(false);
    }
  };

  const loadQuestions = async (testId: string) => {
    setLoadingQs(true);
    try {
      const snap = await getDocs(
        collection(requireDb(), "batches", batch.id, "tests", testId, "questions")
      );
      const list = snap.docs
        .map((d) => ({ ...(d.data() as McqQuestion), id: d.id }))
        .sort((a, b) => (Number(a.orderIndex) || 0) - (Number(b.orderIndex) || 0));
      setQuestions(list);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load questions", "error");
    } finally {
      setLoadingQs(false);
    }
  };

  useEffect(() => {
    loadTests();
  }, [batch.id]);

  useEffect(() => {
    if (selectedTest) loadQuestions(selectedTest.id);
    else setQuestions([]);
  }, [selectedTest?.id]);

  const syncQuestionCount = async (testId: string) => {
    const db = requireDb();
    const qsSnap = await getDocs(collection(db, "batches", batch.id, "tests", testId, "questions"));
    await updateDoc(doc(db, "batches", batch.id, "tests", testId), { totalQuestions: qsSnap.size });
  };

  const savePaper = async () => {
    if (!paperDrawer?.title?.trim()) return toast("Test title is required.", "error");
    setSaving(true);
    try {
      const id = paperDrawer.id || slugifyId(paperDrawer.title, "tst");
      await setDoc(doc(requireDb(), "batches", batch.id, "tests", id), {
        batchId: batch.id,
        title: paperDrawer.title.trim(),
        subjectName: (paperDrawer.subjectName || "Mock Test").trim(),
        durationMinutes: Math.max(1, Number(paperDrawer.durationMinutes) || 15),
        totalQuestions: Number(paperDrawer.totalQuestions) || 0,
        marksPerQuestion: Number(paperDrawer.marksPerQuestion) || 1,
        negativeMarks: Math.max(0, Number(paperDrawer.negativeMarks) || 0),
        isFree: Boolean(paperDrawer.isFree),
        dateLabel: (paperDrawer.dateLabel || "Live Now").trim(),
        orderIndex: Number(paperDrawer.orderIndex) || tests.length + 1,
      });
      toast("Test paper saved!");
      setPaperDrawer(null);
      await loadTests();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const saveQuestion = async () => {
    if (!selectedTest || !qDrawer) return;
    if (!qDrawer.questionHi?.trim() && !qDrawer.questionEn?.trim()) {
      return toast("Enter question in Hindi or English.", "error");
    }
    setSaving(true);
    try {
      const id = qDrawer.id || `q_${Date.now().toString(36)}`;
      await setDoc(doc(requireDb(), "batches", batch.id, "tests", selectedTest.id, "questions", id), {
        orderIndex: Number(qDrawer.orderIndex) || questions.length + 1,
        questionHi: (qDrawer.questionHi || "").trim(),
        questionEn: (qDrawer.questionEn || "").trim(),
        optionsHi: (qDrawer.optionsHi || ["", "", "", ""]).map((s) => s.trim()),
        optionsEn: (qDrawer.optionsEn || ["", "", "", ""]).map((s) => s.trim()),
        correctIndex: Math.min(3, Math.max(0, Number(qDrawer.correctIndex) || 0)),
        explanationHi: (qDrawer.explanationHi || "").trim(),
        explanationEn: (qDrawer.explanationEn || "").trim(),
        subjectTag: (qDrawer.subjectTag || selectedTest.subjectName || "").trim(),
      });
      await syncQuestionCount(selectedTest.id);
      toast("Question saved!");
      setQDrawer(null);
      await loadQuestions(selectedTest.id);
      await loadTests();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const runPreviewParse = (rawText: string, fmt: "json" | "csv") => {
    setImportRaw(rawText);
    setImportError("");
    if (!rawText.trim()) {
      setPreviewRows([]);
      return;
    }
    try {
      const startIdx = questions.length + 1;
      const rows = fmt === "json" ? parseMcqJson(rawText, startIdx) : parseMcqCsv(rawText, startIdx);
      setPreviewRows(rows);
    } catch (e) {
      setPreviewRows([]);
      setImportError(e instanceof Error ? e.message : "Could not parse input.");
    }
  };

  const handleFileUpload = (file?: File) => {
    if (!file) return;
    const isCsv = file.name.toLowerCase().endsWith(".csv");
    const fmt = isCsv ? "csv" : "json";
    setImportFormat(fmt);
    const reader = new FileReader();
    reader.onload = () => runPreviewParse(String(reader.result || ""), fmt);
    reader.readAsText(file, "utf-8");
  };

  const commitBulkImport = async () => {
    if (!selectedTest) return;
    const valid = previewRows.filter((r) => r.errors.length === 0).map((r) => r.question);
    if (!valid.length) return toast("No valid questions to import.", "error");
    setSaving(true);
    try {
      const db = requireDb();
      // Chunk strictly <= 400 writes per Firestore batch limit (500 max)
      for (let i = 0; i < valid.length; i += 400) {
        const wb = writeBatch(db);
        const chunk = valid.slice(i, i + 400);
        chunk.forEach((q, offset) => {
          const ref = doc(db, "batches", batch.id, "tests", selectedTest.id, "questions", q.id);
          wb.set(ref, { ...q, orderIndex: questions.length + i + offset + 1 });
        });
        await wb.commit();
      }
      await syncQuestionCount(selectedTest.id);
      toast(`Imported ${valid.length} bilingual MCQ question${valid.length > 1 ? "s" : ""}!`);
      setImportOpen(false);
      setImportRaw("");
      setPreviewRows([]);
      await loadQuestions(selectedTest.id);
      await loadTests();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Bulk import failed", "error");
    } finally {
      setSaving(false);
    }
  };

  if (selectedTest) {
    const validCount = previewRows.filter((r) => r.errors.length === 0).length;
    const invalidCount = previewRows.length - validCount;
    return (
      <div className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <button
              onClick={() => setSelectedTest(null)}
              className="text-xs font-extrabold text-brand hover:underline inline-flex items-center gap-1 mb-1"
            >
              <ArrowLeft className="w-3.5 h-3.5" /> Back to test papers
            </button>
            <h2 className="text-xl font-extrabold text-ink">{selectedTest.title}</h2>
            <p className="text-xs text-muted">
              {selectedTest.subjectName} • {questions.length} Qs • {selectedTest.durationMinutes} min • +{selectedTest.marksPerQuestion} / -{selectedTest.negativeMarks}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Button
              variant="secondary"
              onClick={() => {
                setImportOpen(true);
                setImportError("");
              }}
            >
              <Upload className="w-4 h-4" /> Bulk JSON / CSV Import
            </Button>
            <Button
              variant="primary"
              onClick={() =>
                setQDrawer({
                  orderIndex: questions.length + 1,
                  questionHi: "",
                  questionEn: "",
                  optionsHi: ["", "", "", ""],
                  optionsEn: ["", "", "", ""],
                  correctIndex: 0,
                  explanationHi: "",
                  explanationEn: "",
                  subjectTag: selectedTest.subjectName,
                })
              }
            >
              <Plus className="w-4 h-4" /> Add Question
            </Button>
          </div>
        </div>

        {loadingQs ? (
          <SkeletonRows count={4} />
        ) : questions.length === 0 ? (
          <EmptyState
            icon={<ClipboardList className="w-6 h-6" />}
            title="No questions yet"
            description="Add bilingual Hindi + English MCQs one-by-one or bulk import via JSON / CSV."
            action={
              <Button variant="primary" onClick={() => setImportOpen(true)}>
                <Upload className="w-4 h-4" /> Import Questions
              </Button>
            }
          />
        ) : (
          <div className="space-y-3">
            {questions.map((q, idx) => (
              <Card key={q.id} className="space-y-2.5">
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex items-center gap-2">
                      <Badge tone="brand">Q{idx + 1}</Badge>
                      {q.subjectTag && <Badge tone="neutral">{q.subjectTag}</Badge>}
                      <Badge tone="success">Ans: {String.fromCharCode(65 + q.correctIndex)}</Badge>
                    </div>
                    {q.questionHi && <p className="text-sm font-bold text-ink">{q.questionHi}</p>}
                    {q.questionEn && <p className="text-sm text-slate">{q.questionEn}</p>}
                  </div>
                  <div className="flex items-center gap-1 shrink-0">
                    <button
                      onClick={() => setQDrawer(q)}
                      className="p-2 rounded-lg text-muted hover:text-ink hover:bg-well"
                    >
                      <Edit3 className="w-4 h-4" />
                    </button>
                    <button
                      onClick={() =>
                        setPendingDelete({
                          label: `question Q${idx + 1}`,
                          run: async () => {
                            await deleteDoc(
                              doc(requireDb(), "batches", batch.id, "tests", selectedTest.id, "questions", q.id)
                            );
                            await syncQuestionCount(selectedTest.id);
                            toast("Question deleted");
                            await loadQuestions(selectedTest.id);
                            await loadTests();
                          },
                        })
                      }
                      className="p-2 rounded-lg text-muted hover:text-danger hover:bg-danger-soft"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-1.5 text-xs">
                  {Array.from({ length: Math.max(q.optionsHi?.length || 0, q.optionsEn?.length || 0, 4) }).map(
                    (_, oi) => {
                      const hi = q.optionsHi?.[oi] || "";
                      const en = q.optionsEn?.[oi] || "";
                      const label = hi && en && hi !== en ? `${hi} / ${en}` : hi || en || "—";
                      const isCorrect = oi === q.correctIndex;
                      return (
                        <div
                          key={oi}
                          className={`px-3 py-1.5 rounded-lg border ${
                            isCorrect
                              ? "bg-success-soft border-success/30 text-success font-bold"
                              : "bg-canvas border-border text-slate"
                          }`}
                        >
                          {String.fromCharCode(65 + oi)}. {label}
                        </div>
                      );
                    }
                  )}
                </div>
              </Card>
            ))}
          </div>
        )}

        {/* Question Form Drawer */}
        <Drawer
          open={Boolean(qDrawer)}
          onClose={() => setQDrawer(null)}
          title={qDrawer?.id ? "Edit Bilingual MCQ" : "Add Bilingual MCQ"}
          width="lg"
          footer={
            <>
              <Button variant="secondary" onClick={() => setQDrawer(null)}>Cancel</Button>
              <Button variant="primary" loading={saving} onClick={saveQuestion}>Save Question</Button>
            </>
          }
        >
          {qDrawer && (
            <div className="space-y-4">
              <div className="grid grid-cols-2 gap-3">
                <Field label="Subject Tag">
                  <Input
                    value={qDrawer.subjectTag || ""}
                    onChange={(e) => setQDrawer({ ...qDrawer, subjectTag: e.target.value })}
                  />
                </Field>
                <Field label="Correct Option">
                  <Select
                    value={qDrawer.correctIndex ?? 0}
                    onChange={(e) => setQDrawer({ ...qDrawer, correctIndex: Number(e.target.value) })}
                  >
                    <option value={0}>Option A (0)</option>
                    <option value={1}>Option B (1)</option>
                    <option value={2}>Option C (2)</option>
                    <option value={3}>Option D (3)</option>
                  </Select>
                </Field>
              </div>
              <Field label="Question (Hindi)">
                <Textarea
                  value={qDrawer.questionHi || ""}
                  onChange={(e) => setQDrawer({ ...qDrawer, questionHi: e.target.value })}
                />
              </Field>
              <Field label="Question (English)">
                <Textarea
                  value={qDrawer.questionEn || ""}
                  onChange={(e) => setQDrawer({ ...qDrawer, questionEn: e.target.value })}
                />
              </Field>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {[0, 1, 2, 3].map((oi) => (
                  <div key={oi} className="space-y-1.5 p-3 rounded-input bg-canvas border border-border">
                    <span className="text-[11px] font-extrabold text-brand">
                      Option {String.fromCharCode(65 + oi)} {qDrawer.correctIndex === oi ? "✓ Correct" : ""}
                    </span>
                    <Input
                      placeholder="Hindi text"
                      value={qDrawer.optionsHi?.[oi] || ""}
                      onChange={(e) => {
                        const next = [...(qDrawer.optionsHi || ["", "", "", ""])];
                        next[oi] = e.target.value;
                        setQDrawer({ ...qDrawer, optionsHi: next });
                      }}
                    />
                    <Input
                      placeholder="English text"
                      value={qDrawer.optionsEn?.[oi] || ""}
                      onChange={(e) => {
                        const next = [...(qDrawer.optionsEn || ["", "", "", ""])];
                        next[oi] = e.target.value;
                        setQDrawer({ ...qDrawer, optionsEn: next });
                      }}
                    />
                  </div>
                ))}
              </div>
              <Field label="Explanation (Hindi)">
                <Textarea
                  value={qDrawer.explanationHi || ""}
                  onChange={(e) => setQDrawer({ ...qDrawer, explanationHi: e.target.value })}
                />
              </Field>
              <Field label="Explanation (English)">
                <Textarea
                  value={qDrawer.explanationEn || ""}
                  onChange={(e) => setQDrawer({ ...qDrawer, explanationEn: e.target.value })}
                />
              </Field>
            </div>
          )}
        </Drawer>

        {/* Bulk Import Drawer */}
        <Drawer
          open={importOpen}
          onClose={() => setImportOpen(false)}
          title="Bulk Import MCQs (JSON / CSV)"
          subtitle="Preview & validate bilingual questions before committing in safe Firestore batches."
          width="xl"
          footer={
            <>
              <Button variant="secondary" onClick={() => setImportOpen(false)}>Cancel</Button>
              <Button
                variant="success"
                disabled={validCount === 0}
                loading={saving}
                onClick={commitBulkImport}
              >
                Import {validCount} Valid Question{validCount === 1 ? "" : "s"}
              </Button>
            </>
          }
        >
          <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-1 p-1 rounded-input border border-border-strong bg-well">
                {(["json", "csv"] as const).map((fmt) => (
                  <button
                    key={fmt}
                    onClick={() => {
                      setImportFormat(fmt);
                      runPreviewParse(importRaw, fmt);
                    }}
                    className={`px-3 h-8 rounded-lg text-xs font-extrabold uppercase ${
                      importFormat === fmt ? "bg-card text-ink border border-border" : "text-muted"
                    }`}
                  >
                    {fmt}
                  </button>
                ))}
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() => downloadTextFile("mcq_template.json", SAMPLE_JSON, "application/json")}
                >
                  <Download className="w-3.5 h-3.5" /> JSON Template
                </Button>
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() => downloadTextFile("mcq_template.csv", SAMPLE_CSV, "text/csv")}
                >
                  <Download className="w-3.5 h-3.5" /> CSV Template
                </Button>
                <label className="cursor-pointer inline-flex items-center gap-1.5 h-9 px-3 rounded-lg bg-brand text-white text-xs font-bold hover:opacity-90">
                  <Upload className="w-3.5 h-3.5" /> Upload File
                  <input
                    type="file"
                    accept=".json,.csv,application/json,text/csv"
                    className="hidden"
                    onChange={(e) => handleFileUpload(e.target.files?.[0])}
                  />
                </label>
              </div>
            </div>

            <Field
              label={`Paste ${importFormat.toUpperCase()} content`}
              hint="Supports up to 300 questions per import. Invalid rows are highlighted and skipped safely."
            >
              <Textarea
                className="font-mono text-xs min-h-[160px]"
                placeholder={importFormat === "json" ? SAMPLE_JSON : SAMPLE_CSV}
                value={importRaw}
                onChange={(e) => runPreviewParse(e.target.value, importFormat)}
              />
            </Field>

            {importError && (
              <div className="rounded-input bg-danger-soft border border-danger/30 p-3 text-xs font-bold text-danger flex items-center gap-2">
                <AlertCircle className="w-4 h-4 shrink-0" /> {importError}
              </div>
            )}

            {previewRows.length > 0 && (
              <div className="space-y-2.5">
                <div className="flex items-center gap-2">
                  <Badge tone="success">
                    <CheckCircle2 className="w-3 h-3" /> {validCount} valid
                  </Badge>
                  {invalidCount > 0 && (
                    <Badge tone="danger">
                      <AlertCircle className="w-3 h-3" /> {invalidCount} invalid (skipped)
                    </Badge>
                  )}
                </div>
                <div className="border border-border rounded-card overflow-x-auto max-h-[300px] overflow-y-auto">
                  <table className="w-full text-left text-xs">
                    <thead className="bg-well text-muted uppercase sticky top-0">
                      <tr>
                        <th className="px-3 py-2">#</th>
                        <th className="px-3 py-2">Question (HI / EN)</th>
                        <th className="px-3 py-2">Ans</th>
                        <th className="px-3 py-2">Status</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-border">
                      {previewRows.map((row) => (
                        <tr key={row.rowNumber} className={row.errors.length ? "bg-danger-soft/30" : ""}>
                          <td className="px-3 py-2 font-mono font-bold text-muted">{row.rowNumber}</td>
                          <td className="px-3 py-2 text-ink max-w-md truncate">
                            {row.question.questionHi || row.question.questionEn || "—"}
                          </td>
                          <td className="px-3 py-2 font-bold">
                            {row.question.correctIndex >= 0 ? String.fromCharCode(65 + row.question.correctIndex) : "?"}
                          </td>
                          <td className="px-3 py-2">
                            {row.errors.length === 0 ? (
                              <Badge tone="success">Ready</Badge>
                            ) : (
                              <span className="text-danger font-bold">{row.errors.join(" ")}</span>
                            )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
          </div>
        </Drawer>

        <ConfirmDialog
          open={Boolean(pendingDelete)}
          title="Delete Question"
          description={`Remove ${pendingDelete?.label || "this question"} from ${selectedTest.title}?`}
          onCancel={() => setPendingDelete(null)}
          onConfirm={async () => {
            if (!pendingDelete) return;
            await pendingDelete.run();
            setPendingDelete(null);
          }}
        />
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-lg font-extrabold text-ink">MCQ Test Series</h2>
          <p className="text-xs text-muted">Create timed objective mocks with negative marking & bilingual questions.</p>
        </div>
        <Button
          variant="primary"
          onClick={() =>
            setPaperDrawer({
              title: "",
              subjectName: subjects[0]?.title || "History",
              durationMinutes: 15,
              marksPerQuestion: 1,
              negativeMarks: 0.25,
              isFree: false,
              dateLabel: "Live Now",
              orderIndex: tests.length + 1,
            })
          }
        >
          <Plus className="w-4 h-4" /> New Test Paper
        </Button>
      </div>

      {loading ? (
        <SkeletonRows count={3} />
      ) : tests.length === 0 ? (
        <EmptyState
          icon={<ClipboardList className="w-6 h-6" />}
          title="No MCQ tests yet"
          description="Create a test paper and import Hindi + English MCQs in seconds."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {tests.map((t) => (
            <Card key={t.id} className="space-y-3">
              <div className="flex items-start justify-between gap-2">
                <div className="flex flex-wrap items-center gap-1.5">
                  <Badge tone="brand">{t.subjectName}</Badge>
                  {t.isFree && <Badge tone="success">Free</Badge>}
                </div>
                <div className="flex items-center gap-1">
                  <button
                    onClick={() => setPaperDrawer(t)}
                    className="p-1.5 rounded-lg text-muted hover:text-ink hover:bg-well"
                  >
                    <Edit3 className="w-4 h-4" />
                  </button>
                  <button
                    onClick={() =>
                      setPendingDelete({
                        label: `test "${t.title}"`,
                        run: async () => {
                          await deleteDoc(doc(requireDb(), "batches", batch.id, "tests", t.id));
                          toast("Test deleted");
                          await loadTests();
                        },
                      })
                    }
                    className="p-1.5 rounded-lg text-muted hover:text-danger hover:bg-danger-soft"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
              <div>
                <h3 className="text-base font-extrabold text-ink">{t.title}</h3>
                <p className="text-xs text-muted mt-0.5">
                  {t.totalQuestions} Questions • {t.durationMinutes} min • +{t.marksPerQuestion} / -{t.negativeMarks} • {t.dateLabel}
                </p>
              </div>
              <Button variant="dark" size="sm" onClick={() => setSelectedTest(t)}>
                Manage Questions & Bulk Import →
              </Button>
            </Card>
          ))}
        </div>
      )}

      <Drawer
        open={Boolean(paperDrawer)}
        onClose={() => setPaperDrawer(null)}
        title={paperDrawer?.id ? "Edit Test Paper" : "Create MCQ Test Paper"}
        width="md"
        footer={
          <>
            <Button variant="secondary" onClick={() => setPaperDrawer(null)}>Cancel</Button>
            <Button variant="primary" loading={saving} onClick={savePaper}>Save Test</Button>
          </>
        }
      >
        {paperDrawer && (
          <div className="space-y-4">
            <Field label="Test Title" required>
              <Input
                value={paperDrawer.title || ""}
                onChange={(e) => setPaperDrawer({ ...paperDrawer, title: e.target.value })}
                placeholder="History Ch 1–4 Objective Mock"
              />
            </Field>
            <div className="grid grid-cols-2 gap-3">
              <Field label="Subject Name">
                <Input
                  value={paperDrawer.subjectName || ""}
                  onChange={(e) => setPaperDrawer({ ...paperDrawer, subjectName: e.target.value })}
                />
              </Field>
              <Field label="Date / Tag Label">
                <Input
                  value={paperDrawer.dateLabel || ""}
                  onChange={(e) => setPaperDrawer({ ...paperDrawer, dateLabel: e.target.value })}
                />
              </Field>
            </div>
            <div className="grid grid-cols-3 gap-3">
              <Field label="Minutes">
                <Input
                  type="number"
                  value={paperDrawer.durationMinutes ?? 15}
                  onChange={(e) => setPaperDrawer({ ...paperDrawer, durationMinutes: Number(e.target.value) })}
                />
              </Field>
              <Field label="+ Marks">
                <Input
                  type="number"
                  step="0.25"
                  value={paperDrawer.marksPerQuestion ?? 1}
                  onChange={(e) => setPaperDrawer({ ...paperDrawer, marksPerQuestion: Number(e.target.value) })}
                />
              </Field>
              <Field label="- Negative">
                <Input
                  type="number"
                  step="0.25"
                  value={paperDrawer.negativeMarks ?? 0}
                  onChange={(e) => setPaperDrawer({ ...paperDrawer, negativeMarks: Number(e.target.value) })}
                />
              </Field>
            </div>
            <Switch
              checked={Boolean(paperDrawer.isFree)}
              onChange={(v) => setPaperDrawer({ ...paperDrawer, isFree: v })}
              label="Free Test"
              description="Visible to students before batch enrollment."
            />
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(pendingDelete)}
        title="Delete Test Paper"
        description={`Delete ${pendingDelete?.label || "this test"}?`}
        onCancel={() => setPendingDelete(null)}
        onConfirm={async () => {
          if (!pendingDelete) return;
          await pendingDelete.run();
          setPendingDelete(null);
        }}
      />
    </div>
  );
};
