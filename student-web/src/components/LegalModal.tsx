"use client";

import React from "react";
import { Mail, MessageCircle, ShieldCheck } from "lucide-react";
import {
  LEGAL_TOPICS,
  SUPPORT_CONFIG,
  type LegalTopicKey,
} from "@/lib/androidParity";
import { Modal } from "./ui";

export const LegalModal: React.FC<{
  topic: LegalTopicKey | null;
  onClose: () => void;
}> = ({ topic, onClose }) => {
  const info = topic ? LEGAL_TOPICS[topic] : null;
  return (
    <Modal
      open={Boolean(info)}
      onClose={onClose}
      title={info?.title || ""}
      subtitle={info?.subtitle || ""}
      maxWidth="max-w-lg"
    >
      {info && (
        <div className="space-y-4">
          <div className="space-y-3 text-sm text-slate leading-relaxed">
            {info.paragraphs.map((p, idx) => (
              <p key={idx}>{p}</p>
            ))}
          </div>

          <div className="rounded-input border border-border bg-canvas p-3.5 flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2 text-xs font-bold text-slate">
              <ShieldCheck className="w-4 h-4 text-success shrink-0" />
              <span>{SUPPORT_CONFIG.hours}</span>
            </div>
            <div className="flex items-center gap-2">
              <a
                href={`mailto:${SUPPORT_CONFIG.email}`}
                className="press-scale inline-flex items-center gap-1.5 h-9 px-3 rounded-lg bg-card border border-border-strong text-xs font-extrabold text-ink hover:bg-well"
              >
                <Mail className="w-3.5 h-3.5" /> Email
              </a>
              <a
                href={`https://wa.me/${SUPPORT_CONFIG.whatsappDigits}`}
                target="_blank"
                rel="noopener noreferrer"
                className="press-scale inline-flex items-center gap-1.5 h-9 px-3 rounded-lg bg-whatsapp text-white text-xs font-extrabold hover:opacity-90"
              >
                <MessageCircle className="w-3.5 h-3.5" /> WhatsApp
              </a>
            </div>
          </div>
        </div>
      )}
    </Modal>
  );
};
