<script>
  import { link } from 'svelte-spa-router';

  let { script } = $props();
</script>

<a
  class="script-row"
  href={`/script/${script.id}`}
  use:link
>
  <div class="script-row-img">
    <img
      src="/casework/script/images/thumb/{script.id}/S"
      alt={script.summary.title}
      loading="lazy"
    />
  </div>

  <div class="script-row-body">
    <h3 class="script-row-title">
      {script.summary.title}
      <span class="badge text-bg-secondary script-row-badge">{script.summary.uid}</span>
    </h3>

    <div class="script-row-authors">
        <i class="fas fa-user-edit text-muted me-1"></i>
        {script.summary.authors.join(', ')}
    </div>

    <p class="script-row-annotation">{script.summary.annotation}</p>
  </div>
</a>

<style>
  .script-row {
    display: flex;
    flex-direction: row !important;
    align-items: flex-start;
    gap: 1rem;
    width: 100%;
    box-sizing: border-box;
    padding: 0.75rem;
    border: 1px solid lightgray;
    border-radius: 8px;
    background-color: white;
    text-decoration: none;
    color: inherit;
    cursor: pointer;
    transition: box-shadow 0.15s ease, border-color 0.15s ease;
  }

  .script-row:hover {
    border-color: #bdbdbd;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  }

  .script-row-img {
    flex: 0 0 auto;
    width: 200px;
    max-width: 40%;
    aspect-ratio: 1 / 1;
    overflow: hidden;
    border-radius: 6px;
    background-color: #f2f2f2;
  }

  .script-row-img img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .script-row-body {
    flex: 1 1 0;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }

  .script-row-title {
    margin: 0 0 0.25rem;
    font-size: 1.1rem;
    font-weight: 600;
    overflow-wrap: anywhere;
  }

  .script-row-badge {
    font-size: 0.6em;
    vertical-align: middle;
    margin-left: 0.4em;
  }

  .script-row-authors {
    margin: 0 0 0.5rem;
    font-size: 0.85rem;
    color: #6c757d;
    overflow-wrap: anywhere;
  }

  .script-row-annotation {
    margin: 0;
    font-size: 0.9rem;
    color: #6c757d;
    white-space: normal;
    overflow-wrap: anywhere;
  }

  @media (max-width: 400px) {
    .script-row {
      flex-direction: column !important;
      align-items: stretch;
    }

    .script-row-img {
      flex: 0 0 auto;
      width: min(200px, 60%);
      max-width: 200px;
    }
  }
</style>