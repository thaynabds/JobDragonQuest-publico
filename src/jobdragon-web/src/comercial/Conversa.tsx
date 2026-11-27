import { useState, type FormEvent } from "react";

import { Button } from "../components/ui";
import type { Mensagem } from "./api";
import { quando } from "./rotulos";
import "./comercial.css";

/** Mensagens de um chamado. O texto aparece sempre como texto (o React escapa), com as quebras de linha preservadas. */
export function Conversa({
  mensagens,
  quemSouEu,
  onEnviar,
  rotuloEnviar,
}: {
  mensagens: Mensagem[];
  quemSouEu: "pessoa" | "equipe";
  onEnviar: (texto: string) => Promise<void>;
  rotuloEnviar: string;
}) {
  const [texto, setTexto] = useState("");
  const [enviando, setEnviando] = useState(false);
  const enviar = async (event: FormEvent) => {
    event.preventDefault();
    if (!texto.trim()) return;
    setEnviando(true);
    try {
      await onEnviar(texto);
      setTexto("");
    } finally {
      setEnviando(false);
    }
  };
  return (
    <>
      <ol className="cm-mensagens">
        {mensagens.map((m) => (
          <li key={m.id} className={`cm-mensagem${m.daEquipe ? " da-equipe" : ""}`}>
            <strong>{m.daEquipe ? (quemSouEu === "equipe" ? "Equipe (você ou colega)" : "Equipe") : quemSouEu === "pessoa" ? "Você" : "Pessoa"}</strong>
            <span className="muted small"> · {quando(m.criadaEm)}</span>
            <p className="cm-texto">{m.texto}</p>
          </li>
        ))}
      </ol>
      <form onSubmit={(e) => void enviar(e)}>
        <label>
          Mensagem
          <textarea value={texto} onChange={(e) => setTexto(e.target.value)} maxLength={5000} rows={4} required />
        </label>
        <Button type="submit" variant="primary" disabled={enviando}>
          {rotuloEnviar}
        </Button>
      </form>
    </>
  );
}
