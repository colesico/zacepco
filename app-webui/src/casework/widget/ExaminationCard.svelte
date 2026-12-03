<script>
  let {
    context,
    onExaminationClick
  } = $props();

  const examinationCluesMap = $derived(
    context.script?.investigation?.examination?.clues ?? {}
  );
  const investigationClues = $derived(
    context.investigation?.state?.clues ?? {}
  );
  const cluesIndex = $derived(context.script?.crime?.clues ?? {});

  const examinationAvailable = $derived(
    context.investigation?.state?.examination?.examinationAvailable
  );

  const exposedClues = $derived(
    Object.keys(examinationCluesMap).filter(
      (cid) => investigationClues[cid]?.discovered === true
    )
  );

  // ——— layout constants ———
  const CARD_INSET = 0;
  const CLUE_SIDE_OFFSET = 0.03;
  const CLUE_TOP = 0.04;

  const FONT_FAMILY = 'system-ui, sans-serif';
  const FONT_SIZE = 0.062;
  const FONT_WEIGHT_ID = 600;
  const FONT_WEIGHT_NAME = 400;

  const PAD_X = 0.022;
  const PAD_Y = 0.010;
  const LABEL_GAP = 0.01;

  const CLUE_FONT_SIZE = FONT_SIZE;
  const CLUE_PAD_X = PAD_X;
  const CLUE_PAD_Y = PAD_Y;
  const CLUE_PILL_H = CLUE_FONT_SIZE + CLUE_PAD_Y * 2;
  const CLUE_STEP_Y = CLUE_PILL_H + LABEL_GAP;

  const CLUE_SEP = ' · ';
  const CLUE_MORE_TEXT = '…';
  const CLUE_MORE_MIN_WIDTH = 0.08;

  const CLUES_AVAILABLE_HEIGHT = 1 - CLUE_TOP - 0.04;
  const CLUES_MAX = Math.max(
    1,
    Math.floor((CLUES_AVAILABLE_HEIGHT - CLUE_PILL_H) / CLUE_STEP_Y) + 1
  );

  // ——— atom graphic constants ———
  const ATOM_RX = 0.24;
  const ATOM_RY = 0.095;
  const ATOM_CORE_R = 0.028;

  // ——— availability badge (Font Awesome Solid fa-microscope, viewBox 0 0 512 512) ———
  const BADGE_MARGIN = 0.03;
  const BADGE_SIZE = 0.088;
  const BADGE_PAD = 0.014;
  const BADGE_BOX_SIZE = BADGE_SIZE + BADGE_PAD * 2;
  const MICROSCOPE_PATH =
    'M160 32c0-17.7 14.3-32 32-32l32 0c17.7 0 32 14.3 32 32c17.7 0 32 14.3 32 32l0 224c0 17.7-14.3 32-32 32c0 17.7-14.3 32-32 32l-32 0c-17.7 0-32-14.3-32-32c0-17.7-14.3-32-32-32l0-224c0-17.7 14.3-32 32-32zM32 448l288 0c70.7 0 128-57.3 128-128s-57.3-128-128-128l0-64c106 0 192 86 192 192c0 49.2-18.5 94-48.9 128l16.9 0c17.7 0 32 14.3 32 32s-14.3 32-32 32l-160 0L32 512c-17.7 0-32-14.3-32-32s14.3-32 32-32zm80-64l192 0c8.8 0 16 7.2 16 16s-7.2 16-16 16l-192 0c-8.8 0-16-7.2-16-16s7.2-16 16-16z';

  // ——— точный расчёт ширины текста через Canvas ———
  let _measureCtx = null;
  const _measureCache = new Map();

  function measureTextWidth(text, fontSize, weight) {
    if (!text) return 0;

    if (typeof document === 'undefined') {
      let w = 0;
      for (const ch of text) {
        if (ch >= 'A' && ch <= 'Z') w += 0.68;
        else if (ch >= 'a' && ch <= 'z') w += 0.50;
        else if (ch >= '0' && ch <= '9') w += 0.60;
        else if (ch === ' ') w += 0.28;
        else w += 0.55;
      }
      return w * fontSize;
    }

    const key = `${weight}|${fontSize}|${text}`;
    const cached = _measureCache.get(key);
    if (cached !== undefined) return cached;

    if (!_measureCtx) {
      _measureCtx = document.createElement('canvas').getContext('2d');
    }

    const BASE = 100;
    _measureCtx.font = `${weight} ${BASE}px ${FONT_FAMILY}`;
    const w = _measureCtx.measureText(text).width * (fontSize / BASE);

    _measureCache.set(key, w);
    return w;
  }

  function fitClueName(clueId, name, maxWidth) {
    if (!name) return '';
    const prefixW =
      measureTextWidth(clueId, CLUE_FONT_SIZE, FONT_WEIGHT_ID) +
      measureTextWidth(CLUE_SEP, CLUE_FONT_SIZE, FONT_WEIGHT_NAME);
    const available = maxWidth - CLUE_PAD_X * 2 - prefixW;
    if (available <= 0) return '';

    if (measureTextWidth(name, CLUE_FONT_SIZE, FONT_WEIGHT_NAME) <= available) {
      return name;
    }
    let lo = 0, hi = name.length;
    while (lo < hi) {
      const mid = Math.ceil((lo + hi) / 2);
      const w = measureTextWidth(
        name.slice(0, mid) + '…',
        CLUE_FONT_SIZE,
        FONT_WEIGHT_NAME
      );
      if (w <= available) lo = mid;
      else hi = mid - 1;
    }
    return name.slice(0, lo) + '…';
  }

  function clueLabelWidth(clueId, namePart) {
    const idW = measureTextWidth(clueId, CLUE_FONT_SIZE, FONT_WEIGHT_ID);
    const nameW = namePart
      ? measureTextWidth(CLUE_SEP + namePart, CLUE_FONT_SIZE, FONT_WEIGHT_NAME)
      : 0;
    return idW + nameW + CLUE_PAD_X * 2;
  }

  function visibleClues(clues) {
    if (clues.length <= CLUES_MAX) {
      return { shown: clues, more: false };
    }
    return { shown: clues.slice(0, Math.max(0, CLUES_MAX - 1)), more: true };
  }

  function handleCardClick() {
    onExaminationClick?.();
  }

  function handleCardKeydown(e) {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault();
      onExaminationClick?.();
    }
  }

  // ——— theme constants ———
  const CARD_BG = '#f2f2f2';
  const FRAME_COLOR = '#2a2a2a';
  const ATOM_COLOR = '#2a2a2a';
  const ACTION_AVAILABLE_COLOR = '#28a745';
  const ACTION_UNAVAILABLE_COLOR = '#dc3545';

  const MAX_CELL_PX = 240;

  const clueMaxW = 1 - CLUE_SIDE_OFFSET * 2;
  const { shown: shownClues, more: hasMoreClues } = $derived(visibleClues(exposedClues));
  const badgeScale = BADGE_SIZE / 512;
  const badgeBoxX = 1 - BADGE_MARGIN - BADGE_BOX_SIZE;
  const badgeBoxY = BADGE_MARGIN;
</script>

<div
  class="examination-wrap"
  style={`--max-cell: ${MAX_CELL_PX}px;`}
>
  <svg
    viewBox="0 0 1 1"
    preserveAspectRatio="xMidYMid meet"
    xmlns="http://www.w3.org/2000/svg"
  >
    <defs>
      <filter
        id="exam-clue-pill-shadow"
        x="-30%"
        y="-30%"
        width="160%"
        height="160%"
      >
        <feDropShadow
          dx="0"
          dy="0.008"
          stdDeviation="0.008"
          flood-color="#000000"
          flood-opacity="0.35"
        />
      </filter>
    </defs>

    <!-- Кликабельная область карточки -->
    <g
      class="examination-card"
      role="button"
      tabindex="0"
      onclick={handleCardClick}
      onkeydown={handleCardKeydown}
    >
      <title>Экспертиза</title>

      <!-- Серый фон -->
      <rect
        x={CARD_INSET}
        y={CARD_INSET}
        width={1 - CARD_INSET * 2}
        height={1 - CARD_INSET * 2}
        fill={CARD_BG}
      />

      <!-- Символ атома тонкими линиями по центру -->
      <g pointer-events="none">
        <ellipse
          cx="0.5"
          cy="0.5"
          rx={ATOM_RX}
          ry={ATOM_RY}
          fill="none"
          stroke={ATOM_COLOR}
          stroke-width="1.5"
          vector-effect="non-scaling-stroke"
        />
        <ellipse
          cx="0.5"
          cy="0.5"
          rx={ATOM_RX}
          ry={ATOM_RY}
          transform="rotate(60 0.5 0.5)"
          fill="none"
          stroke={ATOM_COLOR}
          stroke-width="1.5"
          vector-effect="non-scaling-stroke"
        />
        <ellipse
          cx="0.5"
          cy="0.5"
          rx={ATOM_RX}
          ry={ATOM_RY}
          transform="rotate(120 0.5 0.5)"
          fill="none"
          stroke={ATOM_COLOR}
          stroke-width="1.5"
          vector-effect="non-scaling-stroke"
        />
        <circle
          cx="0.5"
          cy="0.5"
          r={ATOM_CORE_R}
          fill={ATOM_COLOR}
        />
      </g>
    </g>

    <!-- Рамка карточки -->
    <rect
      x={CARD_INSET}
      y={CARD_INSET}
      width={1 - CARD_INSET * 2}
      height={1 - CARD_INSET * 2}
      fill="none"
      stroke={FRAME_COLOR}
      stroke-width="1"
      vector-effect="non-scaling-stroke"
      pointer-events="none"
    />

    <!-- Индикатор доступности экспертизы (правый верхний угол с отступами) -->
    {#if examinationAvailable !== undefined}
      <g pointer-events="none">
        <rect
          x={badgeBoxX}
          y={badgeBoxY}
          width={BADGE_BOX_SIZE}
          height={BADGE_BOX_SIZE}
          rx="0.015"
          fill="#1a1a1a"
          fill-opacity="0.7"
        />
        <g transform={`translate(${badgeBoxX + BADGE_PAD} ${badgeBoxY + BADGE_PAD}) scale(${badgeScale})`}>
          <path
            d={MICROSCOPE_PATH}
            fill={examinationAvailable ? ACTION_AVAILABLE_COLOR : ACTION_UNAVAILABLE_COLOR}
          />
        </g>
      </g>
    {/if}

    <!-- Плашки открытых улик -->
    {#each shownClues as clueId, i}
      {@const clueName = cluesIndex[clueId]?.name ?? ''}
      {@const namePart = fitClueName(clueId, clueName, clueMaxW)}
      {@const w = clueLabelWidth(clueId, namePart)}
      {@const x = CLUE_SIDE_OFFSET}
      {@const y = CLUE_TOP + i * CLUE_STEP_Y}
      <g pointer-events="none">
        <rect
          x={x}
          y={y}
          width={w}
          height={CLUE_PILL_H}
          rx="0.015"
          fill="#ffe89a"
          fill-opacity="0.92"
          stroke="#b8941f"
          stroke-width="0.005"
          filter="url(#exam-clue-pill-shadow)"
        />
        <text
          x={x + w / 2}
          y={y + CLUE_PAD_Y}
          text-anchor="middle"
          dominant-baseline="hanging"
          font-family={FONT_FAMILY}
          font-size={CLUE_FONT_SIZE}
          fill="#7a5f00"
        >
          <tspan font-weight={FONT_WEIGHT_ID}>{clueId}</tspan>
          {#if namePart}
            <tspan font-weight={FONT_WEIGHT_NAME} fill-opacity="0.85">{CLUE_SEP}{namePart}</tspan>
          {/if}
        </text>
      </g>
    {/each}

    <!-- Индикатор «…» если открытых улик больше, чем помещается -->
    {#if hasMoreClues}
      {@const dotsW = Math.max(
        CLUE_MORE_MIN_WIDTH,
        measureTextWidth(CLUE_MORE_TEXT, CLUE_FONT_SIZE, FONT_WEIGHT_ID) + CLUE_PAD_X * 2
      )}
      {@const dotsX = CLUE_SIDE_OFFSET}
      {@const dotsY = CLUE_TOP + shownClues.length * CLUE_STEP_Y}
      <g pointer-events="none">
        <rect
          x={dotsX}
          y={dotsY}
          width={dotsW}
          height={CLUE_PILL_H}
          rx="0.015"
          fill="#ffe89a"
          fill-opacity="0.92"
          stroke="#b8941f"
          stroke-width="0.005"
          filter="url(#exam-clue-pill-shadow)"
        />
        <text
          x={dotsX + dotsW / 2}
          y={dotsY + CLUE_PAD_Y}
          text-anchor="middle"
          dominant-baseline="hanging"
          font-family={FONT_FAMILY}
          font-size={CLUE_FONT_SIZE}
          font-weight={FONT_WEIGHT_ID}
          fill="#7a5f00"
        >{CLUE_MORE_TEXT}</text>
      </g>
    {/if}
  </svg>
</div>

<style>
  .examination-wrap {
    width: 100%;
    max-width: var(--max-cell);
    aspect-ratio: 1 / 1;
    margin: 0;
  }

  .examination-wrap > svg {
    display: block;
    width: 100%;
    height: 100%;
  }

  .examination-card {
    cursor: pointer;
    outline: none;
  }

  .examination-card:focus-visible {
    outline: 2px solid #2563eb;
    outline-offset: 2px;
  }
</style>
