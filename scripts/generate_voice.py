#!/usr/bin/env python3
"""Pré-gera todos os clipes de voz em pt-BR (FranciscaNeural) convertidos para Ogg/Opus."""

import asyncio
import hashlib
import os
import subprocess
import sys
import tempfile
from pathlib import Path

import edge_tts

VOICE = "pt-BR-FranciscaNeural"
RATE = "-4%"
PITCH = "+2Hz"
OUT_DIR = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "voice"


def clip_filename(text: str) -> str:
    digest = hashlib.sha256(text.strip().encode("utf-8")).hexdigest()[:12]
    return f"{digest}.ogg"


def collect_phrases() -> list[str]:
    phrases: set[str] = set()

    def add(s: str) -> None:
        s = s.strip()
        if s:
            phrases.add(s)

    # UI e feedback
    for s in [
        "Escolha uma atividade para começar.",
        "Você descobriu! Muito bem.",
        "Vamos tentar de novo?",
        "Um par!",
        "Uma nova descoberta!",
        "2 novas descobertas!",
        "3 novas descobertas!",
        "4 novas descobertas!",
        "5 novas descobertas!",
        "Que tal fazer uma pausa e brincar fora da tela?",
        "Quase! Procure a sombra igualzinha à peça.",
        "Esse pedacinho vai em outro lugar. Olhe a sombra!",
        "Ops! O caminho bateu em um obstáculo. Vamos tentar de novo?",
        "Quase chegou! Falta mais algum passinho.",
        "Vamos ouvir a música de novo!",
        "Temos:",
    ]:
        add(s)

    # Dados do currículo (espelham exatamente Curriculum.kt)
    colors = [
        ("coral", "vermelho", "vermelha"),
        ("blue", "azul", "azul"),
        ("yellow", "amarelo", "amarela"),
        ("green", "verde", "verde"),
    ]
    shapes = [
        ("circle", "círculo", False),
        ("triangle", "triângulo", False),
        ("square", "quadrado", False),
        ("star", "estrela", True),
    ]
    icon_labels = {
        "apple": "maçã", "flower": "flor", "leaf": "folha", "bird": "passarinho", "bunny": "coelho",
        "cat": "gato", "fish": "peixe", "ball": "bola", "moon": "lua", "house": "casa", "sun": "sol",
        "duck": "pato", "spring": "mola", "snail": "caracol", "drum": "tambor", "wing": "asa",
        "road": "rua", "hand": "mão", "bread": "pão", "bee": "abelha", "sheep": "ovelha",
        "ring": "anel", "brush": "pincel", "boot": "bota", "drop": "gota", "frog": "sapo",
    }
    rhyme_pairs = [
        ("cat", "duck"), ("ball", "spring"), ("sun", "snail"), ("flower", "drum"), ("house", "wing"),
        ("moon", "road"), ("bread", "hand"), ("bee", "sheep"), ("ring", "brush"), ("boot", "drop"),
    ]
    initial_sound_groups = {
        "P": ["duck", "fish", "brush"],
        "B": ["ball", "boot"],
        "G": ["cat", "drop"],
        "M": ["apple", "hand", "spring"],
        "C": ["house", "bunny", "snail"],
        "F": ["flower", "leaf"],
        "A": ["bee", "ring", "wing"],
        "S": ["sun", "frog"],
    }
    emotions = ["feliz", "triste", "bravo", "surpreso", "assustado"]
    emotion_stories = [
        "Nina ganhou uma flor linda do seu amigo passarinho.",
        "O gato Bento caiu e deixou o sorvete no chão.",
        "Alguém derrubou a torre que Tito construiu com tanto cuidado.",
        "Uma caixa se abriu sozinha e saiu um balão colorido!",
        "Veio um trovão bem forte e escuro lá fora.",
        "Bento achou a bola que estava perdida no jardim.",
        "O peixinho perdeu seu amigo perto da pedra do lago.",
        "Nina tentou encaixar o bloco e ele escapou três vezes.",
        "O coelho encontrou um arco-íris gigante depois da chuva!",
        "Uma borboleta pousou de repente bem no nariz do sapo.",
    ]
    objects = [
        "a maçã", "a flor", "o passarinho", "o coelho", "o gato",
        "o peixe", "a bola", "a lua", "a casa", "o sol",
    ]
    words = [
        ("SOL", ["SOL"]), ("FLOR", ["FLOR"]), ("MAÇÃ", ["MA", "ÇÃ"]),
        ("GATO", ["GA", "TO"]), ("BOLA", ["BO", "LA"]), ("LUA", ["LU", "A"]),
        ("CASA", ["CA", "SA"]), ("PEIXE", ["PEI", "XE"]),
        ("COELHO", ["CO", "E", "LHO"]), ("PÁSSARO", ["PÁS", "SA", "RO"]),
    ]
    stories = [
        ("Nina, a coelha, encontrou uma maçã no jardim. Ela dividiu a maçã com seu amigo passarinho.", "Qual fruta Nina dividiu?"),
        ("O passarinho Tito recolheu uma flor amarela. Depois, levou a flor para perto de sua casa.", "O que Tito recolheu?"),
        ("O gato Bento brincava com uma bola. Quando o sol apareceu, Bento levou a bola para o jardim.", "Com o que Bento brincava?"),
        ("A lua apareceu no céu. Nina, a coelha, guardou seus brinquedos e foi descansar.", "O que apareceu no céu?"),
        ("Tito viu um peixe nadando no lago. O peixe passou por uma pedra e mergulhou devagar.", "Qual animal estava no lago?"),
        ("Bento encontrou Nina em frente à casa. O gato e a coelha entraram juntos para brincar.", "Onde os amigos entraram?"),
    ]

    # Nomes individuais das figuras (usados em rhyme / sound_start)
    for lbl in icon_labels.values():
        add(lbl)

    # Rhyme
    for a, b in rhyme_pairs:
        ma, mb = icon_labels[a], icon_labels[b]
        add(f"Qual desenho rima com {ma}?")
        add(f"Qual desenho rima com {mb}?")
        add(f"Fale em voz alta: {ma} e {mb} terminam parecido.")
        add(f"Fale em voz alta: {mb} e {ma} terminam parecido.")

    # Sound start
    for group in initial_sound_groups.values():
        for item in group:
            m = icon_labels[item]
            add(f"Qual começa igual a {m}?")
            add(f"Ouça o primeiro som de {m} e procure quem começa igual.")

    # Emotions
    for adj in emotions:
        add(f"Qual rostinho está {adj}?")
    add("Observe a boca e os olhinhos de cada rosto.")
    for st in emotion_stories:
        add(st)
    add("Como o amigo se sentiu?")
    add("Pense no que aconteceu e olhe a expressão de cada rostinho.")

    # Dual sort
    for _, sname, is_fem in shapes:
        for _, masc, fem in colors:
            cname = fem if is_fem else masc
            add(f"Encontre o desenho: {sname} {cname}.")
    add("Observe as duas coisas juntas: a forma e a cor.")

    # Drag fit, puzzle, trace, arrows, music
    for s in [
        "Encaixe cada forma na sua sombra.",
        "Arraste a peça colorida até a sombra igual. Você também pode tocar na peça e depois na sombra.",
        "Monte o quebra-cabeça!",
        "Toque ou arraste cada pedacinho para o lugar certo da figura.",
        "Siga o caminho pontilhado com o dedo.",
        "Comece no desenho verde e leve o dedo devagar até o outro lado.",
        "Monte o caminho do coelho com as setas.",
        "Olhe para onde o coelho precisa ir, desvie das pedras e aperte Ir!",
        "Ouça e repita as notas do jardim.",
        "Preste atenção na ordem das cores e dos sons.",
    ]:
        add(s)

    # Toddler games
    add("Qual desenho é igual ao modelo?")
    add("Olhe o desenho grande e procure outro igual.")
    for tname in objects:
        add(f"Encontre {tname}.")
        add(f"Vamos procurar {tname} juntos.")

    for s in [
        "Em qual desenho a flor está dentro da caixa?",
        "Em qual desenho a flor está fora da caixa?",
        "Procure a flor no espaço de dentro da caixa.",
        "Procure a flor ao lado de fora da caixa.",
        "Qual copo está cheio?",
        "Qual copo está vazio?",
        "Procure o copo com água até perto da borda.",
        "Procure o copo sem água.",
        "Qual torre é igual à torre do modelo?",
        "Olhe a cor dos blocos de baixo para cima.",
        "Qual meia faz par com esta?",
        "Procure a mesma cor e o mesmo desenho na meia.",
        "Qual grupo tem uma maçã para cada coelho?",
        "Dê uma maçã para um coelho. Depois, uma para o próximo.",
        "Qual cor continua o caminho?",
        "As cores aparecem uma de cada vez e depois se repetem.",
    ]:
        add(s)

    # Extra games
    for s in [
        "Qual grupo tem mais maçãs?",
        "Qual grupo tem menos maçãs?",
        "Conte as maçãs de cada grupo e compare.",
        "Qual desenho é o maior?",
        "Qual desenho é o menor?",
        "As formas são iguais. Compare o espaço que cada uma ocupa.",
        "Em qual desenho a flor está acima da caixa?",
        "Em qual desenho a flor está abaixo da caixa?",
        "Em qual desenho a flor está à esquerda da caixa?",
        "Em qual desenho a flor está à direita da caixa?",
        "A esquerda fica deste lado: ←.",
        "A direita fica deste lado: →.",
        "Procure a flor na parte de cima da caixa.",
        "Procure a flor na parte de baixo da caixa.",
        "Qual desenho combina com esta sombra?",
        "Observe o contorno, sem se preocupar com a cor.",
        "Qual destes desenhos é um animal?",
        "Qual destes desenhos é uma planta ou parte de uma planta?",
        "Procure um ser vivo que é um animal.",
        "Folhas, flores e frutos fazem parte de plantas.",
        "Qual destas letras é uma vogal?",
        "As vogais são A, E, I, O e U.",
        "As maçãs riscadas saíram do grupo. Conte as que ficaram.",
        "Quantos lugares estão ocupados na casinha?",
        "A primeira linha tem cinco lugares. Conte os círculos preenchidos.",
        "Ouça a história outra vez e observe o que aconteceu.",
    ]:
        add(s)

    # Letters
    for ch in "ABCDEFGHJKLMNPRSTUVZ":
        add(f"Qual é a letra minúscula que combina com {ch}?")
        add(f"A letra {ch} também pode ser escrita assim: {ch.lower()}.")

    # Initial & syllables
    for w, syl in words:
        wl = w.lower()
        first = w[0]
        add(f"Qual é a primeira letra de {wl}?")
        add(f"Observe a primeira letra: {first}.")
        add(f"Quantos pedacinhos tem a palavra {wl}?")
        add(f"Fale devagar: {', '.join(syl)}. Conte uma batida para cada pedacinho.")

    # Subtract (segmentos compostos)
    for a in range(2, 11):
        add(f"Havia {a} maçãs.")
    for b in range(1, 11):
        add(f"Tiramos {b}. Quantas ficaram?")

    # Stories
    for txt, q in stories:
        add(txt)
        add(q)

    # Base games
    for _, _, fem in colors:
        add(f"Encontre a flor de cor {fem}.")
    add("Observe a cor das pétalas.")
    add("Qual forma é igual à do desenho?")
    for _, sname, _ in shapes:
        add(f"Procure o {sname}.")
    for s in [
        "Quantas maçãs você consegue contar?",
        "Toque em cada maçã e conte devagar.",
        "Encontre os pares que são iguais.",
        "Vire duas cartas. Lembre onde cada desenho está.",
        "Qual desenho completa a sequência?",
        "Diga os nomes das formas e procure a repetição.",
        "Qual desenho tem uma forma diferente?",
        "A cor é igual. Compare o contorno dos desenhos.",
        "Juntando os dois grupos, quantas maçãs temos?",
        "Conte as maçãs de um grupo e continue no outro.",
        "Qual número falta na escada?",
        "Conte os números em ordem.",
    ]:
        add(s)

    return sorted(phrases)


async def generate_one(sem: asyncio.Semaphore, text: str, idx: int, total: int, tmp_dir: Path) -> bool:
    out_file = OUT_DIR / clip_filename(text)
    if out_file.exists() and out_file.stat().st_size > 400:
        return True

    mp3_file = tmp_dir / f"{out_file.stem}.mp3"
    async with sem:
        for attempt in range(1, 4):
            try:
                communicate = edge_tts.Communicate(text, VOICE, rate=RATE, pitch=PITCH)
                await communicate.save(str(mp3_file))
                proc = subprocess.run(
                    [
                        "ffmpeg", "-y", "-loglevel", "error",
                        "-i", str(mp3_file),
                        "-ac", "1", "-ar", "24000",
                        "-c:a", "libopus", "-b:a", "24k",
                        "-vbr", "on", "-application", "voip",
                        str(out_file),
                    ],
                    check=True,
                )
                if mp3_file.exists():
                    mp3_file.unlink()
                if proc.returncode == 0 and out_file.exists() and out_file.stat().st_size > 400:
                    if idx % 20 == 0 or idx == total:
                        print(f"[{idx}/{total}] OK: {text[:48]}")
                    return True
            except Exception as exc:
                print(f"[{idx}/{total}] Tentativa {attempt} falhou para '{text[:40]}': {exc}", file=sys.stderr)
                await asyncio.sleep(1.5 * attempt)
        return False


async def main() -> int:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    phrases = collect_phrases()
    print(f"Total de frases únicas: {len(phrases)} -> {OUT_DIR}")

    # Limpa arquivos órfãos que não batem com nenhuma frase atual
    expected = {clip_filename(p) for p in phrases}
    for f in OUT_DIR.glob("*.ogg"):
        if f.name not in expected:
            f.unlink()

    sem = asyncio.Semaphore(6)
    with tempfile.TemporaryDirectory(prefix="jardim-tts-") as tmp:
        tmp_dir = Path(tmp)
        results = await asyncio.gather(
            *[generate_one(sem, p, i + 1, len(phrases), tmp_dir) for i, p in enumerate(phrases)]
        )

    ok = sum(1 for r in results if r)
    failed = len(results) - ok
    total_bytes = sum(f.stat().st_size for f in OUT_DIR.glob("*.ogg"))
    print(f"Concluído: {ok}/{len(phrases)} OK, {failed} falhas, {total_bytes / 1024:.1f} KiB ({total_bytes / (1024 * 1024):.2f} MiB)")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    raise SystemExit(asyncio.run(main()))
