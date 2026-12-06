#!/usr/bin/env python3
"""
PitchPerfeito CLI for Termux (Android Terminal).
Zero-dependency Python 3 terminal interface with search, category filters,
responsive table display, full CRUD (create, read, update, delete with confirmation),
and optional Gemini pitch generation when GEMINI_API_KEY is set in the environment.
"""

from __future__ import annotations

import json
import os
import shutil
import sys
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Callable

ALLOWED_AUDIENCES = ("Criadores", "Vendedores", "Startups")
FILTER_OPTIONS = ("Todos",) + ALLOWED_AUDIENCES
DEFAULT_FORMATS = ("Reels 45s", "Reels 30s", "Áudio WhatsApp", "Pitch 60s")
DEFAULT_TONES = ("Direto e prático", "Provocador", "Consultivo", "Empático")
MIN_DURATION = 10
MAX_DURATION = 300

DEFAULT_DB_PATH = Path(__file__).resolve().parent / "pitches_db.json"


def now_iso() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat()


def load_records(db_path: Path = DEFAULT_DB_PATH) -> list[dict[str, Any]]:
    if not db_path.exists():
        return []
    try:
        raw = db_path.read_text(encoding="utf-8").strip()
        if not raw:
            return []
        data = json.loads(raw)
        return data if isinstance(data, list) else []
    except (OSError, json.JSONDecodeError) as exc:
        print(f"Aviso: não foi possível ler {db_path}: {exc}", file=sys.stderr)
        return []


def save_records(records: list[dict[str, Any]], db_path: Path = DEFAULT_DB_PATH) -> None:
    db_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = db_path.with_suffix(".tmp")
    tmp_path.write_text(
        json.dumps(records, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    tmp_path.replace(db_path)


def filter_and_sort_records(
    records: list[dict[str, Any]],
    search_query: str = "",
    category: str = "Todos",
    favorites_only: bool = False,
    sort_by: str = "updatedAt",
    ascending: bool = False,
) -> list[dict[str, Any]]:
    query = search_query.strip().lower()
    matched = []
    for item in records:
        if category != "Todos" and item.get("audience") != category:
            continue
        if favorites_only and not item.get("favorite", False):
            continue
        if query:
            haystack = " ".join(
                str(item.get(field, ""))
                for field in (
                    "title",
                    "audience",
                    "format",
                    "tone",
                    "hookText",
                    "bodyText",
                    "ctaText",
                )
            ).lower()
            if query not in haystack:
                continue
        matched.append(item)

    def sort_key(rec: dict[str, Any]) -> Any:
        if sort_by == "title":
            return str(rec.get("title", "")).lower()
        if sort_by == "audience":
            return str(rec.get("audience", "")).lower()
        if sort_by == "durationSeconds":
            return int(rec.get("durationSeconds", 0))
        return str(rec.get("updatedAt") or rec.get("createdAt") or "")

    return sorted(matched, key=sort_key, reverse=not ascending)


def validate_record(payload: dict[str, Any]) -> dict[str, Any]:
    title = str(payload.get("title", "")).strip()[:120]
    if not title:
        raise ValueError("O título não pode ficar vazio.")

    audience = str(payload.get("audience", "")).strip()
    if audience not in ALLOWED_AUDIENCES:
        raise ValueError(f"Categoria inválida. Escolha entre: {', '.join(ALLOWED_AUDIENCES)}.")

    fmt = str(payload.get("format", "")).strip()[:40]
    if not fmt:
        raise ValueError("O formato não pode ficar vazio.")

    try:
        duration = int(payload.get("durationSeconds", 45))
    except (TypeError, ValueError) as exc:
        raise ValueError("A duração deve ser um número inteiro em segundos.") from exc
    if duration < MIN_DURATION or duration > MAX_DURATION:
        raise ValueError(f"A duração deve estar entre {MIN_DURATION} e {MAX_DURATION} segundos.")

    tone = str(payload.get("tone", "")).strip()[:40]
    if not tone:
        raise ValueError("O tom da fala não pode ficar vazio.")

    problem = str(payload.get("problemAnswer", "")).strip()[:600]
    if not problem:
        raise ValueError("O problema e público-alvo não podem ficar vazios.")

    offer = str(payload.get("offerAnswer", "")).strip()[:400]
    if not offer:
        raise ValueError("A oferta/diferencial não pode ficar vazia.")

    hook = str(payload.get("hookText", "")).strip()[:600]
    if not hook:
        raise ValueError("O gancho não pode ficar vazio.")

    body = str(payload.get("bodyText", "")).strip()[:2500]
    if not body:
        raise ValueError("O desenvolvimento do roteiro não pode ficar vazio.")

    cta = str(payload.get("ctaText", "")).strip()[:600]
    if not cta:
        raise ValueError("A chamada para ação (CTA) não pode ficar vazia.")

    whatsapp = str(payload.get("whatsappMessage", "")).strip()[:1500]
    if not whatsapp:
        raise ValueError("A mensagem de WhatsApp não pode ficar vazia.")

    raw_hooks = payload.get("extraHooks", [])
    extra_hooks = [str(h).strip() for h in raw_hooks if str(h).strip()][:10]

    timestamp = now_iso()
    return {
        "id": str(payload.get("id") or uuid.uuid4().hex[:12]),
        "title": title,
        "audience": audience,
        "format": fmt,
        "durationSeconds": duration,
        "durationLabel": f"{duration}s",
        "tone": tone,
        "problemAnswer": problem,
        "offerAnswer": offer,
        "hookText": hook,
        "bodyText": body,
        "ctaText": cta,
        "extraHooks": extra_hooks,
        "whatsappMessage": whatsapp,
        "favorite": bool(payload.get("favorite", False)),
        "createdAt": str(payload.get("createdAt") or timestamp),
        "updatedAt": timestamp,
    }


def create_record(
    records: list[dict[str, Any]],
    payload: dict[str, Any],
    db_path: Path = DEFAULT_DB_PATH,
) -> dict[str, Any]:
    record = validate_record(payload)
    records.append(record)
    save_records(records, db_path)
    return record


def update_record(
    records: list[dict[str, Any]],
    record_id: str,
    updates: dict[str, Any],
    db_path: Path = DEFAULT_DB_PATH,
) -> dict[str, Any]:
    for idx, existing in enumerate(records):
        if existing.get("id") == record_id:
            merged = {**existing, **updates, "id": record_id, "createdAt": existing.get("createdAt")}
            validated = validate_record(merged)
            records[idx] = validated
            save_records(records, db_path)
            return validated
    raise KeyError(f"Registro '{record_id}' não encontrado.")


def delete_record(
    records: list[dict[str, Any]],
    record_id: str,
    db_path: Path = DEFAULT_DB_PATH,
) -> dict[str, Any]:
    for idx, existing in enumerate(records):
        if existing.get("id") == record_id:
            removed = records.pop(idx)
            save_records(records, db_path)
            return removed
    raise KeyError(f"Registro '{record_id}' não encontrado.")


def truncate(text: str, width: int) -> str:
    if width <= 1:
        return text[:width]
    if len(text) <= width:
        return text
    return text[: width - 1] + "…"


def format_table(records: list[dict[str, Any]], term_width: int | None = None) -> str:
    if not records:
        return "(Nenhum registro encontrado para os filtros atuais.)"

    width = term_width or shutil.get_terminal_size((80, 24)).columns
    if width < 68:
        # Compact stacked view for narrow Termux portrait screens
        lines = []
        for idx, rec in enumerate(records, start=1):
            star = "★" if rec.get("favorite") else "☆"
            lines.append(
                f"[{idx}] {star} {rec.get('title', '')} ({rec.get('durationLabel', '')})\n"
                f"    ID: {rec.get('id')} | {rec.get('audience')} • {rec.get('format')} • {rec.get('tone')}"
            )
        return "\n".join(lines)

    w_idx = 3
    w_fav = 3
    w_cat = 11
    w_fmt = 14
    w_dur = 7
    w_tone = 16 if width >= 92 else 0
    fixed = w_idx + w_fav + w_cat + w_fmt + w_dur + (w_tone + 3 if w_tone else 0) + 15
    w_title = max(16, min(36, width - fixed))

    headers = [f"{'#':<{w_idx}}", f"{'Fav':<{w_fav}}", f"{'Título':<{w_title}}", f"{'Categoria':<{w_cat}}", f"{'Formato':<{w_fmt}}", f"{'Duração':<{w_dur}}"]
    if w_tone:
        headers.append(f"{'Tom':<{w_tone}}")
    header_line = " | ".join(headers)
    sep_line = "-" * len(header_line)

    rows = [header_line, sep_line]
    for idx, rec in enumerate(records, start=1):
        star = "★" if rec.get("favorite") else "☆"
        cols = [
            f"{idx:<{w_idx}}",
            f"{star:<{w_fav}}",
            f"{truncate(str(rec.get('title', '')), w_title):<{w_title}}",
            f"{truncate(str(rec.get('audience', '')), w_cat):<{w_cat}}",
            f"{truncate(str(rec.get('format', '')), w_fmt):<{w_fmt}}",
            f"{str(rec.get('durationLabel', '')):<{w_dur}}",
        ]
        if w_tone:
            cols.append(f"{truncate(str(rec.get('tone', '')), w_tone):<{w_tone}}")
        rows.append(" | ".join(cols))
    return "\n".join(rows)


def generate_pitch_with_gemini(
    audience: str,
    fmt: str,
    duration_seconds: int,
    tone: str,
    problem: str,
    offer: str,
) -> dict[str, Any]:
    api_key = os.environ.get("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise RuntimeError(
            "Defina GEMINI_API_KEY no Termux (ex.: export GEMINI_API_KEY=sua_chave) para gerar com IA."
        )

    prompt = (
        "Crie um pitch em Português do Brasil e retorne APENAS JSON válido com as chaves: "
        "title, durationSeconds (int), hookText, bodyText, ctaText, extraHooks (lista de 3 strings), whatsappMessage.\n"
        f"Categoria: {audience}\nFormato: {fmt} ({duration_seconds}s)\nTom: {tone}\n"
        f"Problema/público: {problem}\nOferta/CTA: {offer}"
    )
    url = (
        "https://generativelanguage.googleapis.com/v1beta/models/"
        "gemini-2.5-flash:generateContent"
    )
    body = json.dumps(
        {
            "contents": [{"parts": [{"text": prompt}]}],
            "generationConfig": {"responseMimeType": "application/json"},
        }
    ).encode("utf-8")
    req = urllib.request.Request(
        url,
        data=body,
        headers={
            "Content-Type": "application/json",
            "x-goog-api-key": api_key,
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            resp_data = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        raise RuntimeError(f"Erro HTTP {exc.code} ao chamar Gemini.") from exc
    except urllib.error.URLError as exc:
        raise RuntimeError(f"Erro de rede ao chamar Gemini: {exc.reason}") from exc

    text = resp_data["candidates"][0]["content"]["parts"][0]["text"]
    generated = json.loads(text)
    return {
        "title": generated.get("title", "Pitch IA"),
        "audience": audience,
        "format": fmt,
        "durationSeconds": int(generated.get("durationSeconds", duration_seconds)),
        "tone": tone,
        "problemAnswer": problem,
        "offerAnswer": offer,
        "hookText": generated.get("hookText", ""),
        "bodyText": generated.get("bodyText", ""),
        "ctaText": generated.get("ctaText", ""),
        "extraHooks": generated.get("extraHooks", []),
        "whatsappMessage": generated.get("whatsappMessage", ""),
        "favorite": False,
    }


def prompt_choice(
    label: str,
    options: tuple[str, ...],
    default: str,
    input_fn: Callable[[str], str] = input,
) -> str:
    print(f"\n{label}:")
    for idx, opt in enumerate(options, start=1):
        marker = " (padrão)" if opt == default else ""
        print(f"  {idx}. {opt}{marker}")
    raw = input_fn("Escolha pelo número ou Enter para padrão: ").strip()
    if not raw:
        return default
    if raw.isdigit():
        num = int(raw)
        if 1 <= num <= len(options):
            return options[num - 1]
    if raw in options:
        return raw
    return default


def prompt_field(
    label: str,
    current: str = "",
    required: bool = True,
    input_fn: Callable[[str], str] = input,
) -> str:
    hint = f" [{current}]" if current else ""
    while True:
        val = input_fn(f"{label}{hint}: ").strip()
        if not val and current:
            return current
        if val or not required:
            return val
        print("Este campo é obrigatório.")


def select_record(
    visible: list[dict[str, Any]],
    action_label: str,
    input_fn: Callable[[str], str] = input,
) -> dict[str, Any] | None:
    if not visible:
        print("Nenhum registro visível na lista atual.")
        return None
    raw = input_fn(f"Número (#) ou ID do registro para {action_label}: ").strip()
    if not raw:
        return None
    if raw.isdigit():
        idx = int(raw) - 1
        if 0 <= idx < len(visible):
            return visible[idx]
    for rec in visible:
        if rec.get("id") == raw:
            return rec
    print("Registro não encontrado.")
    return None


def show_record_detail(rec: dict[str, Any]) -> None:
    print("\n" + "=" * 60)
    print(f"TÍTULO:    {rec.get('title')} ({rec.get('durationLabel')})")
    print(f"ID:        {rec.get('id')}")
    print(f"CATEGORIA: {rec.get('audience')} | FORMATO: {rec.get('format')} | TOM: {rec.get('tone')}")
    print(f"FAVORITO:  {'Sim ★' if rec.get('favorite') else 'Não ☆'}")
    print("-" * 60)
    print(f"PROBLEMA:  {rec.get('problemAnswer')}")
    print(f"OFERTA:    {rec.get('offerAnswer')}")
    print(f"\n[GANCHO 0-3s]\n{rec.get('hookText')}")
    print(f"\n[DESENVOLVIMENTO]\n{rec.get('bodyText')}")
    print(f"\n[CTA]\n{rec.get('ctaText')}")
    hooks = rec.get("extraHooks") or []
    if hooks:
        print("\n[GANCHOS EXTRAS]")
        for i, h in enumerate(hooks, start=1):
            print(f"  {i}. {h}")
    print(f"\n[WHATSAPP]\n{rec.get('whatsappMessage')}")
    print("=" * 60)


def run_cli(
    db_path: Path = DEFAULT_DB_PATH,
    input_fn: Callable[[str], str] = input,
) -> None:
    records = load_records(db_path)
    search_query = ""
    category = "Todos"
    favorites_only = False
    sort_by = "updatedAt"
    ascending = False

    while True:
        visible = filter_and_sort_records(
            records=records,
            search_query=search_query,
            category=category,
            favorites_only=favorites_only,
            sort_by=sort_by,
            ascending=ascending,
        )
        print("\n=== PitchPerfeito Termux CLI ===")
        print(
            f"Filtros: busca='{search_query or '-'}' | categoria={category} | "
            f"favoritos={'Sim' if favorites_only else 'Não'} | "
            f"registros={len(visible)}/{len(records)}"
        )
        print(format_table(visible))
        print(
            "\nComandos: "
            "[1] Buscar  [2] Categoria  [3] Favoritos  [4] Ordenar  "
            "[5] Novo  [6] Ver  [7] Editar  [8] Excluir  [9] Favoritar  "
            "[10] Gerar com IA  [0] Sair"
        )
        choice = input_fn("Opção: ").strip()

        if choice == "0":
            print("Encerrando PitchPerfeito CLI.")
            break
        if choice == "1":
            search_query = input_fn("Texto da busca (vazio limpa): ").strip()
        elif choice == "2":
            category = prompt_choice("Filtrar por categoria", FILTER_OPTIONS, category, input_fn)
        elif choice == "3":
            favorites_only = not favorites_only
        elif choice == "4":
            col = prompt_choice(
                "Ordenar por",
                ("updatedAt", "title", "audience", "durationSeconds"),
                sort_by,
                input_fn,
            )
            if col == sort_by:
                ascending = not ascending
            else:
                sort_by = col
                ascending = col != "updatedAt"
        elif choice == "5":
            try:
                title = prompt_field("Título", input_fn=input_fn)
                aud = prompt_choice("Categoria", ALLOWED_AUDIENCES, "Criadores", input_fn)
                fmt = prompt_field("Formato", current="Reels 45s", input_fn=input_fn)
                dur_raw = prompt_field("Duração em segundos (10-300)", current="45", input_fn=input_fn)
                tone = prompt_field("Tom da fala", current="Direto e prático", input_fn=input_fn)
                prob = prompt_field("Problema e público-alvo", input_fn=input_fn)
                offer = prompt_field("Oferta / diferencial", input_fn=input_fn)
                hook = prompt_field("Gancho viral (0-3s)", input_fn=input_fn)
                body = prompt_field("Desenvolvimento do roteiro", input_fn=input_fn)
                cta = prompt_field("Chamada para ação (CTA)", input_fn=input_fn)
                hooks_raw = prompt_field("Ganchos extras separados por ';' (opcional)", required=False, input_fn=input_fn)
                wa = prompt_field("Mensagem WhatsApp", input_fn=input_fn)
                fav_raw = input_fn("Marcar como favorito? (s/N): ").strip().lower()
                created = create_record(
                    records,
                    {
                        "title": title,
                        "audience": aud,
                        "format": fmt,
                        "durationSeconds": dur_raw,
                        "tone": tone,
                        "problemAnswer": prob,
                        "offerAnswer": offer,
                        "hookText": hook,
                        "bodyText": body,
                        "ctaText": cta,
                        "extraHooks": [h.strip() for h in hooks_raw.split(";") if h.strip()],
                        "whatsappMessage": wa,
                        "favorite": fav_raw in ("s", "sim", "y", "yes"),
                    },
                    db_path=db_path,
                )
                print(f"Registro '{created['title']}' criado com ID {created['id']}.")
            except ValueError as exc:
                print(f"Erro de validação: {exc}")
        elif choice == "6":
            target = select_record(visible, "visualizar", input_fn)
            if target:
                show_record_detail(target)
        elif choice == "7":
            target = select_record(visible, "editar", input_fn)
            if target:
                try:
                    title = prompt_field("Título", current=target["title"], input_fn=input_fn)
                    aud = prompt_choice("Categoria", ALLOWED_AUDIENCES, target["audience"], input_fn)
                    fmt = prompt_field("Formato", current=target["format"], input_fn=input_fn)
                    dur_raw = prompt_field(
                        "Duração em segundos (10-300)",
                        current=str(target["durationSeconds"]),
                        input_fn=input_fn,
                    )
                    tone = prompt_field("Tom da fala", current=target["tone"], input_fn=input_fn)
                    prob = prompt_field("Problema e público-alvo", current=target["problemAnswer"], input_fn=input_fn)
                    offer = prompt_field("Oferta / diferencial", current=target["offerAnswer"], input_fn=input_fn)
                    hook = prompt_field("Gancho viral", current=target["hookText"], input_fn=input_fn)
                    body = prompt_field("Desenvolvimento", current=target["bodyText"], input_fn=input_fn)
                    cta = prompt_field("CTA", current=target["ctaText"], input_fn=input_fn)
                    wa = prompt_field("Mensagem WhatsApp", current=target["whatsappMessage"], input_fn=input_fn)
                    updated = update_record(
                        records,
                        target["id"],
                        {
                            "title": title,
                            "audience": aud,
                            "format": fmt,
                            "durationSeconds": dur_raw,
                            "tone": tone,
                            "problemAnswer": prob,
                            "offerAnswer": offer,
                            "hookText": hook,
                            "bodyText": body,
                            "ctaText": cta,
                            "whatsappMessage": wa,
                        },
                        db_path=db_path,
                    )
                    print(f"Registro '{updated['title']}' atualizado.")
                except ValueError as exc:
                    print(f"Erro de validação: {exc}")
        elif choice == "8":
            target = select_record(visible, "excluir", input_fn)
            if target:
                confirm = input_fn(
                    f"Confirmar exclusão permanente de '{target['title']}'? (s/N): "
                ).strip().lower()
                if confirm in ("s", "sim"):
                    delete_record(records, target["id"], db_path=db_path)
                    print("Registro excluído.")
                else:
                    print("Exclusão cancelada.")
        elif choice == "9":
            target = select_record(visible, "alternar favorito", input_fn)
            if target:
                updated = update_record(
                    records,
                    target["id"],
                    {"favorite": not target.get("favorite", False)},
                    db_path=db_path,
                )
                status = "adicionado aos favoritos" if updated["favorite"] else "removido dos favoritos"
                print(f"'{updated['title']}' {status}.")
        elif choice == "10":
            try:
                aud = prompt_choice("Categoria", ALLOWED_AUDIENCES, "Criadores", input_fn)
                fmt = prompt_choice("Formato", DEFAULT_FORMATS, "Reels 45s", input_fn)
                dur = int(prompt_field("Duração (s)", current="45", input_fn=input_fn))
                tone = prompt_choice("Tom", DEFAULT_TONES, "Direto e prático", input_fn)
                prob = prompt_field("Qual problema resolve e para quem?", input_fn=input_fn)
                offer = prompt_field("Qual oferta/diferencial e CTA?", input_fn=input_fn)
                payload = generate_pitch_with_gemini(aud, fmt, dur, tone, prob, offer)
                created = create_record(records, payload, db_path=db_path)
                print(f"Pitch gerado com IA e salvo com ID {created['id']}!")
            except (RuntimeError, ValueError, KeyError, json.JSONDecodeError) as exc:
                print(f"Não foi possível gerar com IA: {exc}")
        else:
            print("Opção inválida.")


if __name__ == "__main__":
    try:
        run_cli()
    except (KeyboardInterrupt, EOFError):
        print("\nSaindo...")
