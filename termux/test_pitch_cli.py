import tempfile
import unittest
from pathlib import Path

from pitch_cli import (
    create_record,
    delete_record,
    filter_and_sort_records,
    format_table,
    load_records,
    run_cli,
    update_record,
)


def valid_payload(title: str = "Pitch Teste", audience: str = "Criadores", favorite: bool = False) -> dict:
    return {
        "title": title,
        "audience": audience,
        "format": "Reels 45s",
        "durationSeconds": 45,
        "tone": "Direto e prático",
        "problemAnswer": "Problema teste",
        "offerAnswer": "Oferta teste",
        "hookText": "Gancho teste",
        "bodyText": "Corpo teste",
        "ctaText": "CTA teste",
        "extraHooks": ["Contraste • Extra"],
        "whatsappMessage": "Mensagem teste",
        "favorite": favorite,
    }


class PitchCliTests(unittest.TestCase):
    def test_crud_and_filtering(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            db_path = Path(tmp) / "pitches.json"
            records = load_records(db_path)
            self.assertEqual(records, [])

            r1 = create_record(records, valid_payload("Alpha Reels", "Criadores", True), db_path)
            r2 = create_record(records, valid_payload("Beta Vendas", "Vendedores", False), db_path)
            self.assertEqual(len(load_records(db_path)), 2)

            filtered_cat = filter_and_sort_records(records, category="Vendedores")
            self.assertEqual([r["id"] for r in filtered_cat], [r2["id"]])

            filtered_search = filter_and_sort_records(records, search_query="alpha")
            self.assertEqual([r["id"] for r in filtered_search], [r1["id"]])

            updated = update_record(records, r2["id"], {"title": "Beta Vendas v2", "favorite": True}, db_path)
            self.assertEqual(updated["title"], "Beta Vendas v2")
            self.assertTrue(updated["favorite"])

            delete_record(records, r1["id"], db_path)
            self.assertEqual([r["id"] for r in load_records(db_path)], [r2["id"]])

    def test_responsive_table_narrow_and_wide(self) -> None:
        recs = [valid_payload("Pitch Compacto", "Startups", True)]
        recs[0]["id"] = "abc123"
        recs[0]["durationLabel"] = "45s"

        narrow = format_table(recs, term_width=52)
        self.assertIn("ID: abc123", narrow)

        wide = format_table(recs, term_width=100)
        self.assertIn("Título", wide)
        self.assertIn("Pitch Compacto", wide)

    def test_interactive_delete_confirmation_and_exit(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            db_path = Path(tmp) / "pitches.json"
            records = []
            created = create_record(records, valid_payload("Para Excluir"), db_path)

            answers = iter(["8", created["id"], "n", "8", "1", "s", "0"])
            run_cli(db_path=db_path, input_fn=lambda _: next(answers))
            self.assertEqual(load_records(db_path), [])


if __name__ == "__main__":
    unittest.main()
