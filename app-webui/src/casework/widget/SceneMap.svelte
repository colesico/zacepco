<script>
  let { context, onLocationClick, onWayClick, selectedId = null } = $props();

  const scene = $derived(context.script.crime.scene);
  const rows = $derived(scene.size.rows);
  const cols = $derived(scene.size.cols);

  let internalSelection = $state({ type: null, id: null });
  const activeSelection = $derived(
    selectedId ? { type: 'location', id: selectedId } : internalSelection
  );

  const investigationLocations = $derived(
    context.investigation?.state?.scene?.locations ?? {}
  );

  const investigationWays = $derived(
    context.investigation?.state?.scene?.ways ?? {}
  );

  const investigationClues = $derived(
    context.investigation?.state?.clues ?? {}
  );

  const cluesIndex = $derived(context.script?.crime?.clues ?? {});

  const allLocIndex = $derived(
    new Map(
      Object.values(scene.locations)
        .filter((l) => l.pos)
        .map((l) => {
          const inv = investigationLocations[l.id] || {};
          const staticClues = Array.isArray(l.clues) ? l.clues : [];
          const exposedClues = staticClues.filter(
            (cid) => investigationClues[cid]?.discovered === true
          );
          return {
            ...l,
            hidden: inv.hidden ?? l.hidden,
            searchAvailable: inv.searchAvailable,
            exposedClues
          };
        })
        .map((l) => [`${l.pos.row}:${l.pos.col}`, l])
    )
  );

  const locIndex = $derived(
    new Map(
      Array.from(allLocIndex.entries()).filter(([, l]) => !l.hidden)
    )
  );

  const locById = $derived(
    new Map(Object.values(scene.locations).map((l) => [l.id, l]))
  );

  const gridPath = $derived.by(() => {
    const parts = [];
    for (let r = 0; r <= rows; r++) parts.push(`M0 ${r}H${cols}`);
    for (let c = 0; c <= cols; c++) parts.push(`M${c} 0V${rows}`);
    return parts.join('');
  });

  const waysToDraw = $derived.by(() => {
    const ways = scene.ways ?? {};
    const result = [];
    for (const way of Object.values(ways)) {
      const isHidden = (investigationWays[way.id]?.hidden ?? way.hidden) === true;
      if (isHidden) continue;

      const [aId, bId] = way.locations ?? [];
      if (!aId || !bId) continue;

      const a = locById.get(aId);
      const b = locById.get(bId);
      if (!a?.pos || !b?.pos) continue;

      const aHidden = (investigationLocations[aId]?.hidden ?? a.hidden) === true;
      const bHidden = (investigationLocations[bId]?.hidden ?? b.hidden) === true;
      if (aHidden || bHidden) continue;

      const ar = a.pos.row, ac = a.pos.col;
      const br = b.pos.row, bc = b.pos.col;

      let mx, my, vertical;
      if (ar === br && Math.abs(ac - bc) === 1) {
        mx = Math.min(ac, bc);
        my = ar - 0.5;
        vertical = false;
      } else if (ac === bc && Math.abs(ar - br) === 1) {
        mx = ac - 0.5;
        my = Math.min(ar, br);
        vertical = true;
      } else {
        continue;
      }

      const description = way.description ?? '';
      result.push({
        id: way.id,
        description,
        clickable: description.trim().length > 0,
        mx,
        my,
        vertical
      });
    }
    return result;
  });

  const cellsToFrame = $derived(
    Array.from(locIndex.values()).map((l) => ({
      id: l.id,
      x: l.pos.col - 1,
      y: l.pos.row - 1
    }))
  );

  // ——— layout constants ———
  const CARD_INSET = 0;
  const LABEL_OFFSET = CARD_INSET;
  const CLUE_SIDE_OFFSET = 0.03;
  const NAME_SIDE_MARGIN = 0.03;

  const FONT_FAMILY = 'system-ui, sans-serif';
  const FONT_SIZE = 0.062;
  const FONT_WEIGHT_ID = 600;
  const FONT_WEIGHT_NAME = 400;

  const PAD_X = 0.022;
  const PAD_Y = 0.010;
  const PILL_H = FONT_SIZE + PAD_Y * 2;

  const LABEL_GAP = 0.01;
  const CLUE_TOP = LABEL_OFFSET + PILL_H + LABEL_GAP;

  const NAME_BOTTOM_MARGIN = 0.10;
  const NAME_WIDTH = 1 - NAME_SIDE_MARGIN * 2;
  const NAME_PAD_Y = 0.018;
  const NAME_PILL_H = FONT_SIZE + NAME_PAD_Y * 2;

  const CLUE_FONT_SIZE = FONT_SIZE;
  const CLUE_PAD_X = PAD_X;
  const CLUE_PAD_Y = PAD_Y;
  const CLUE_PILL_H = CLUE_FONT_SIZE + CLUE_PAD_Y * 2;
  const CLUE_STEP_Y = CLUE_PILL_H + LABEL_GAP;

  const CLUE_SEP = ' · ';
  const CLUE_MORE_TEXT = '…';
  const CLUE_MORE_MIN_WIDTH = 0.08;

  const CLUES_AVAILABLE_HEIGHT = 1 - NAME_BOTTOM_MARGIN - NAME_PILL_H - CLUE_TOP;
  const CLUES_MAX = Math.max(
    1,
    Math.floor((CLUES_AVAILABLE_HEIGHT - CLUE_PILL_H) / CLUE_STEP_Y) + 1
  );

  // ——— question icon (Font Awesome Solid fa-circle-question, viewBox 0 0 512 512) ———
  const QUESTION_SIZE = 0.34;
  const CIRCLE_QUESTION_PATH =
    'M256 512A256 256 0 1 0 256 0a256 256 0 1 0 0 512zM169.8 165.3c7.9-22.3 29.1-37.3 52.8-37.3l58.3 0c34.9 0 63.1 28.3 63.1 63.1c0 22.6-12.1 43.5-31.7 54.8L280 264.4c-.2 13-10.9 23.6-24 23.6c-13.3 0-24-10.7-24-24l0-13.5c0-8.6 4.6-16.5 12.1-20.8l44.3-25.4c4.7-2.7 7.6-7.7 7.6-13.1c0-8.4-6.8-15.1-15.1-15.1l-58.3 0c-3.4 0-6.4 2.1-7.5 5.3l-.4 1.2c-4.4 12.5-18.2 19-30.6 14.6s-19-18.2-14.6-30.6l.4-1.2zM224 352a32 32 0 1 1 64 0 32 32 0 1 1 -64 0z';

  // ——— search-availability magnifier icon (Font Awesome fa-magnifying-glass) ———
  const BADGE_SIZE = 0.082;
  const BADGE_PAD = 0.014;
  const BADGE_BOX_SIZE = BADGE_SIZE + BADGE_PAD * 2;
  const BADGE_GAP = 0.012;
  const MAGNIFYING_GLASS_PATH =
    'M416 208c0 45.9-14.9 88.3-40 122.7L502.6 457.4c12.5 12.5 12.5 32.8 0 45.3s-32.8 12.5-45.3 0L330.7 376c-34.4 25.2-76.8 40-122.7 40C93.1 416 0 322.9 0 208S93.1 0 208 0S416 93.1 416 208zM208 352a144 144 0 1 0 0-288 144 144 0 1 0 0 288z';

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

  function labelWidth(text) {
    return measureTextWidth(text, FONT_SIZE, FONT_WEIGHT_NAME) + PAD_X * 2;
  }

  function fitName(text) {
    const available = NAME_WIDTH - PAD_X * 2;
    if (measureTextWidth(text, FONT_SIZE, FONT_WEIGHT_NAME) <= available) {
      return text;
    }
    let lo = 0, hi = text.length;
    while (lo < hi) {
      const mid = Math.ceil((lo + hi) / 2);
      const w = measureTextWidth(
        text.slice(0, mid) + '…',
        FONT_SIZE,
        FONT_WEIGHT_NAME
      );
      if (w <= available) lo = mid;
      else hi = mid - 1;
    }
    return text.slice(0, lo) + '…';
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

  function isLocationSelected(locId) {
    return activeSelection.type === 'location' && activeSelection.id === locId;
  }

  function isWaySelected(wayId) {
    return activeSelection.type === 'way' && activeSelection.id === wayId;
  }

  function handleLocationClick(locId) {
    internalSelection = { type: 'location', id: locId };
    onLocationClick?.(locId);
  }

  function handleLocationKeydown(e, locId) {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault();
      internalSelection = { type: 'location', id: locId };
      onLocationClick?.(locId);
    }
  }

  function handleWayClick(wayId) {
    internalSelection = { type: 'way', id: wayId };
    onWayClick?.(wayId);
  }

  function handleWayKeydown(e, wayId) {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault();
      internalSelection = { type: 'way', id: wayId };
      onWayClick?.(wayId);
    }
  }

  function handleBackgroundClick() {
    internalSelection = { type: null, id: null };
  }

  // ——— theme constants ———
  const MAP_BG = '#f2f2f2';
  const FRAME_COLOR = '#2a2a2a';
  const WAY_BORDER_COLOR = '#2a2a2a';
  const WAY_ARROW_COLOR = '#555555';
  const WAY_CLICKABLE_ARROW_COLOR = '#ffffff';
  const WAY_FILL = '#c2c2c2';
  const WAY_CLICKABLE_FILL = '#ffffff';
  const WAY_FILL_OPACITY = 0.70;
  const WAY_CLICKABLE_FILL_OPACITY = 0.55;
  const SELECTED_COLOR = '#f5b400';
  const HIDDEN_QUESTION_COLOR = '#7a7a7a';
  const SEARCH_AVAILABLE_COLOR = '#28a745';
  const NOT_SEARCHABLE_COLOR = '#dc3545';

  const WAY_HALF_X = 0.055;
  const WAY_HALF_Y = 0.150;
  const WAY_RX     = 0.020;
  const WAY_ARROW_PATH =
    'M-0.045 0L-0.005 -0.026L-0.005 0.026Z' +
    'M0.045 0L0.005 -0.026L0.005 0.026Z';

  const MAX_CELL_PX = 240;
</script>

{#if rows > 0 && cols > 0}
  <div
    class="map-wrap"
    style={`--cols: ${cols}; --rows: ${rows}; --max-cell: ${MAX_CELL_PX}px;`}
  >
    <svg
      viewBox="0 0 {cols} {rows}"
      preserveAspectRatio="xMidYMid meet"
      xmlns="http://www.w3.org/2000/svg"
    >
      <defs>
        <filter
          id="clue-pill-shadow"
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

      <rect
        x="0"
        y="0"
        width={cols}
        height={rows}
        fill={MAP_BG}
        style="cursor: default;"
        onclick={handleBackgroundClick}
      />

      {#each Array(rows) as _, r}
        {#each Array(cols) as _, c}
          {@const loc = allLocIndex.get(`${r + 1}:${c + 1}`)}
          {#if loc}
            {#if loc.hidden}
              {@const questionScale = QUESTION_SIZE / 512}
              {@const questionSize = 512 * questionScale}
              <g
                transform={`translate(${c + 0.5 - questionSize / 2} ${r + 0.5 - questionSize / 2}) scale(${questionScale})`}
                pointer-events="none"
              >
                <path d={CIRCLE_QUESTION_PATH} fill={HIDDEN_QUESTION_COLOR} />
              </g>
            {:else}
              <image
                href="/casework/script/images/thumb/{context.investigation.scriptId}/{loc.id}"
                x={c + CARD_INSET}
                y={r + CARD_INSET}
                width={1 - CARD_INSET * 2}
                height={1 - CARD_INSET * 2}
                preserveAspectRatio="xMidYMid slice"
                class="location-image"
                role="button"
                tabindex="0"
                onclick={() => handleLocationClick(loc.id)}
                onkeydown={(e) => handleLocationKeydown(e, loc.id)}
              >
                <title>{loc.name || 'Локация'}</title>
              </image>
            {/if}
          {/if}
        {/each}
      {/each}

      <path
        d={gridPath}
        fill="none"
        stroke="#8c8c8c"
        stroke-width="1"
        stroke-dasharray="4 4"
        vector-effect="non-scaling-stroke"
        pointer-events="none"
      />

      {#each cellsToFrame as cell}
        <rect
          x={cell.x + CARD_INSET}
          y={cell.y + CARD_INSET}
          width={1 - CARD_INSET * 2}
          height={1 - CARD_INSET * 2}
          fill="none"
          stroke={FRAME_COLOR}
          stroke-width="1"
          vector-effect="non-scaling-stroke"
          pointer-events="none"
        />
      {/each}

      {#each cellsToFrame as cell}
        {#if isLocationSelected(cell.id)}
          <rect
            x={cell.x + CARD_INSET}
            y={cell.y + CARD_INSET}
            width={1 - CARD_INSET * 2}
            height={1 - CARD_INSET * 2}
            fill="none"
            stroke={SELECTED_COLOR}
            stroke-width="3"
            vector-effect="non-scaling-stroke"
            pointer-events="none"
          />
        {/if}
      {/each}

      {#each waysToDraw as w (w.id)}
        <g
          class={w.clickable ? 'way-clickable' : 'way-static'}
          transform={`translate(${w.mx} ${w.my}) rotate(${w.vertical ? 90 : 0})`}
          role={w.clickable ? 'button' : undefined}
          tabindex={w.clickable ? '0' : undefined}
          onclick={w.clickable ? () => handleWayClick(w.id) : undefined}
          onkeydown={w.clickable ? (e) => handleWayKeydown(e, w.id) : undefined}
        >
          <title>{w.id}{w.description ? ' — ' + w.description : ''}</title>
          <rect
            x={-WAY_HALF_X}
            y={-WAY_HALF_Y}
            width={WAY_HALF_X * 2}
            height={WAY_HALF_Y * 2}
            rx={WAY_RX}
            ry={WAY_RX}
            fill={w.clickable ? WAY_CLICKABLE_FILL : WAY_FILL}
            fill-opacity={w.clickable ? WAY_CLICKABLE_FILL_OPACITY : WAY_FILL_OPACITY}
            stroke={WAY_BORDER_COLOR}
            stroke-width="1"
            vector-effect="non-scaling-stroke"
          />
          <path
            d={WAY_ARROW_PATH}
            fill={w.clickable ? WAY_CLICKABLE_ARROW_COLOR : WAY_ARROW_COLOR}
            stroke="none"
            pointer-events="none"
          />
          {#if isWaySelected(w.id)}
            <rect
              x={-WAY_HALF_X}
              y={-WAY_HALF_Y}
              width={WAY_HALF_X * 2}
              height={WAY_HALF_Y * 2}
              rx={WAY_RX}
              ry={WAY_RX}
              fill="none"
              stroke={SELECTED_COLOR}
              stroke-width="3"
              vector-effect="non-scaling-stroke"
              pointer-events="none"
            />
          {/if}
        </g>
      {/each}

      {#each Array(rows) as _, r}
        {#each Array(cols) as _, c}
          {@const anyLoc = allLocIndex.get(`${r + 1}:${c + 1}`)}
          {#if anyLoc}
            {@const idW = labelWidth(anyLoc.id)}
            {@const idX = c + 1 - LABEL_OFFSET - idW}

            <!-- location id (top-right, dark pill) -->
            <g pointer-events="none">
              <rect
                x={idX}
                y={r + LABEL_OFFSET}
                width={idW}
                height={PILL_H}
                rx="0.015"
                fill="#1a1a1a"
                fill-opacity="0.7"
              />
              <text
                x={idX + idW / 2}
                y={r + LABEL_OFFSET + PAD_Y}
                text-anchor="middle"
                dominant-baseline="hanging"
                font-family={FONT_FAMILY}
                font-weight={FONT_WEIGHT_NAME}
                font-size={FONT_SIZE}
                fill="#ffffff"
              >{anyLoc.id}</text>
            </g>

            {@const loc = locIndex.get(`${r + 1}:${c + 1}`)}
            {#if loc}
              {@const clueMaxW = 1 - CLUE_SIDE_OFFSET * 2}
              {@const { shown: shownClues, more: hasMoreClues } = visibleClues(loc.exposedClues)}

              <!-- search-availability magnifier badge -->
              {#if loc.searchAvailable !== undefined}
                {@const boxX = idX + (idW - BADGE_BOX_SIZE) / 2}
                {@const boxY = r + LABEL_OFFSET + PILL_H + BADGE_GAP}
                {@const iconX = boxX + BADGE_PAD}
                {@const iconY = boxY + BADGE_PAD}
                {@const scale = BADGE_SIZE / 512}
                <g pointer-events="none">
                  <rect
                    x={boxX}
                    y={boxY}
                    width={BADGE_BOX_SIZE}
                    height={BADGE_BOX_SIZE}
                    rx="0.015"
                    fill="#1a1a1a"
                    fill-opacity="0.7"
                  />
                  <g transform={`translate(${iconX} ${iconY}) scale(${scale})`}>
                    <path
                      d={MAGNIFYING_GLASS_PATH}
                      fill={loc.searchAvailable ? SEARCH_AVAILABLE_COLOR : NOT_SEARCHABLE_COLOR}
                    />
                  </g>
                </g>
              {/if}

              <!-- clue pills -->
              {#each shownClues as clueId, i}
                {@const clueName = cluesIndex[clueId]?.name ?? ''}
                {@const namePart = fitClueName(clueId, clueName, clueMaxW)}
                {@const w = clueLabelWidth(clueId, namePart)}
                {@const x = c + CLUE_SIDE_OFFSET}
                {@const y = r + CLUE_TOP + i * CLUE_STEP_Y}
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
                    filter="url(#clue-pill-shadow)"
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

              {#if hasMoreClues}
                {@const dotsW = Math.max(
                  CLUE_MORE_MIN_WIDTH,
                  measureTextWidth(CLUE_MORE_TEXT, CLUE_FONT_SIZE, FONT_WEIGHT_ID) + CLUE_PAD_X * 2
                )}
                {@const dotsX = c + CLUE_SIDE_OFFSET}
                {@const dotsY = r + CLUE_TOP + shownClues.length * CLUE_STEP_Y}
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
                    filter="url(#clue-pill-shadow)"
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

              {#if loc.name}
                {@const fittedName = fitName(loc.name)}
                {@const nx = c + NAME_SIDE_MARGIN}
                {@const ny = r + 1 - NAME_BOTTOM_MARGIN - NAME_PILL_H}
                <g pointer-events="none">
                  <rect
                    x={nx}
                    y={ny}
                    width={NAME_WIDTH}
                    height={NAME_PILL_H}
                    rx="0.015"
                    fill="#1a1a1a"
                    fill-opacity="0.7"
                  />
                  <text
                    x={c + 0.5}
                    y={ny + NAME_PAD_Y}
                    text-anchor="middle"
                    dominant-baseline="hanging"
                    font-family={FONT_FAMILY}
                    font-weight={FONT_WEIGHT_NAME}
                    font-size={FONT_SIZE}
                    fill="#ffffff"
                  >{fittedName}</text>
                </g>
              {/if}
            {/if}
          {/if}
        {/each}
      {/each}
    </svg>
  </div>
{/if}

<style>
  .map-wrap {
    width: 100%;
    max-width: calc(var(--cols) * var(--max-cell));
    aspect-ratio: var(--cols) / var(--rows);
    margin: 0 auto;
  }

  .map-wrap > svg {
    display: block;
    width: 100%;
    height: 100%;
  }

  .location-image {
    cursor: pointer;
    outline: none;
  }

  .location-image:focus-visible {
    outline: 2px solid #2563eb;
    outline-offset: 2px;
  }

  .location-image::-moz-focus-inner {
    border: 0;
  }

  .way-clickable {
    cursor: pointer;
    outline: none;
  }

  .way-clickable:focus-visible {
    outline: 2px solid #2563eb;
    outline-offset: 2px;
  }
</style>
