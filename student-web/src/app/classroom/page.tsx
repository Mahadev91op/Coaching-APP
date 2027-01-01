"use client";

import React from "react";
import Link from "next/link";
import { PlaySquare, FileText, ArrowRight, LogIn, BookOpen } from "lucide-react";
import { useApp } from "@/lib/store";
import { Badge, Button, Card, EmptyState, SectionHeader } from "@/components/ui";

export default function ClassroomIndexPage() {
  const { user, enrollments, openAuthModal } = useApp();

  const courses = enrollments.filter((e) => e.itemType === "COURSE");
  const unlockedNotes = enrollments.filter((e) => e.itemType === "NOTE");

  if (!user) {
    return (
      <div className="space-y-6 animate-fade-up">
        <SectionHeader
          title="My Classes"
          subtitle="Watch lectures, download DPPs, attend live classes, and track test scores."
        />
        <EmptyState
          icon={<PlaySquare className="w-6 h-6" />}
          title="Sign in to open your classroom"
          description="Use the same Google account as your DevSam Academy Android app to sync all enrolled batches and progress."
          action={
            <Button
              variant="dark"
              onClick={() => openAuthModal("Sign in with Google to access your enrolled batches.")}
            >
              <LogIn className="w-4 h-4" /> Sign in with Google
            </Button>
          }
        />
      </div>
    );
  }

  return (
    <div className="space-y-8 animate-fade-up">
      <SectionHeader
        title="My Classes"
        subtitle="Your enrolled batches & unlocked study materials, synced live with Android."
        action={
          <Link href="/batches">
            <Button variant="secondary" size="sm">
              Explore More Batches
            </Button>
          </Link>
        }
      />

      {courses.length === 0 ? (
        <EmptyState
          icon={<BookOpen className="w-6 h-6" />}
          title="No enrolled batches yet"
          description="Explore our batches or complete payment to unlock live classes, DPPs, and MCQ mock tests."
          action={
            <Link href="/batches">
              <Button variant="primary">Explore Batches</Button>
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {courses.map((enr) => (
            <Card key={enr.id} className="flex flex-col gap-4">
              <div className="flex items-start justify-between gap-2">
                <Badge tone="brand">Active Batch</Badge>
                <span className="text-xs font-extrabold text-ink tabular-nums">
                  {enr.progressPercent || 0}% complete
                </span>
              </div>
              <h3 className="text-lg font-extrabold text-ink line-clamp-2">{enr.title}</h3>
              <div className="w-full h-2 rounded-full bg-well overflow-hidden">
                <div
                  className="h-full bg-brand rounded-full transition-all"
                  style={{ width: `${Math.min(100, enr.progressPercent || 0)}%` }}
                />
              </div>
              <p className="text-xs text-muted tabular-nums">
                {(enr.completedLessonIds || []).length} lessons completed •{" "}
                {(enr.completedDppIds || []).length} DPPs done
              </p>
              <Link href={`/classroom/${enr.itemId}`} className="mt-auto">
                <Button variant="dark" className="w-full">
                  Open Classroom <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
            </Card>
          ))}
        </div>
      )}

      {unlockedNotes.length > 0 && (
        <section>
          <SectionHeader
            title="Unlocked Notes"
            subtitle="Read your purchased PDF and image notes anytime."
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {unlockedNotes.map((note) => (
              <Link
                key={note.id}
                href={`/notes/${note.itemId}`}
                className="press-scale rounded-card border border-border-strong bg-card p-4 flex items-center justify-between gap-3 hover:border-brand/50"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <div className="w-10 h-10 rounded-input bg-success-soft text-success flex items-center justify-center shrink-0">
                    <FileText className="w-5 h-5" />
                  </div>
                  <div className="min-w-0">
                    <p className="text-sm font-extrabold text-ink truncate">{note.title}</p>
                    <p className="text-[11px] text-success font-bold">Unlocked • Read Now</p>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-muted shrink-0" />
              </Link>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
