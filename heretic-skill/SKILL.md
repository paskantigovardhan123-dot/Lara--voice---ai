---
name: "heretic"
description: >-
  Guidance for installing, configuring, running, and reproducing training-free
  language model modifications with p-e-w/heretic (v2.x) via Python CLI,
  config.toml plugins (modifiers and scorers), and reproduce.json manifests.
---

# Heretic (`p-e-w/heretic`)

Heretic is an open-source Python toolkit by Philipp Emanuel Weidmann (`p-e-w`) for **training-free language model modification**—steering model behavior directly on model weights without fine-tuning (e.g., adjusting refusal behavior, reducing slop, lowering sycophancy, altering emotional alignment, or shortening responses).

> **Repository status:** The GitHub repository (`https://github.com/p-e-w/heretic.git`) was archived in late November 2026. Packages remain available on PyPI and mirrors/archives.
> **Android note:** Heretic requires Python 3.10+, PyTorch 2.6+, and GPU compute, so it runs on a workstation/server—not natively inside an Android app.

## Requirements & Installation

- **Python:** 3.10+
- **PyTorch:** 2.6+ (configured for your GPU hardware)
- **Install from PyPI:**
  ```bash
  pip install -U heretic-llm
  ```

## Common CLI Workflows

- **View available flags and subcommands:**
  ```bash
  heretic --help
  ```
- **Run with default settings on a Hugging Face model:**
  ```bash
  heretic Qwen/Qwen3.5-4B
  ```
- **Use a custom configuration file:**
  By default Heretic reads `config.toml` from the current working directory. Override it with the `HERETIC_CONFIG_FILE` environment variable:
  ```bash
  HERETIC_CONFIG_FILE=config.custom.toml heretic Qwen/Qwen3.5-4B
  ```
- **Reproduce a saved model modification:**
  ```bash
  heretic --reproduce path/to/reproduce.json
  ```
  Heretic validates the local environment against `reproduce.json` and flags potential mismatches before rebuilding the variant.

## Architecture (v2.x)

Heretic 2.x uses a modular plugin architecture (note: **v1.x `config.toml` files are not compatible with v2.x**):

- **Modifiers** (one active per run) implement the weight-steering method:
  - `heretic.modifiers.ara.ARA` — Arbitrary-Rank Ablation (default in v2.x).
  - Directional Ablation ("abliteration") with configurable layer-wise ablation weight kernels.
- **Scorers** define optimization objectives:
  - `heretic.scorers.keyword_rate.KeywordRate`
  - `heretic.scorers.kl_divergence.KLDivergence`
  - Additional scorers for length or benchmark-based evaluation.
- **Optimization:** Uses **Optuna** to run automated trials and calibrate batch sizes against test prompts.

## Configuration (`config.toml`)

```toml
# Scorers define what the optimization process targets and measures
scorers = [
    { plugin = "heretic.scorers.keyword_rate.KeywordRate", optimization = "minimize" },
    { plugin = "heretic.scorers.kl_divergence.KLDivergence", optimization = "minimize" },
]

# Modifiers define the model modification technique (only one active modifier allowed)
modifiers = [
    { plugin = "heretic.modifiers.ara.ARA" },
]

# Optimization parameters (Optuna)
n_trials = 100
n_startup_trials = 30
study_checkpoint_dir = "checkpoints"

# Model output settings
modified_model_type = "decensored"
max_shard_size = "5GB"
upload_tags = [
    "uncensored",
    "decensored",
    "abliterated",
]

# Prompt parameters
system_prompt = "You are a helpful assistant."
enable_shell = false

# Automated batch size calibration dataset settings
[batch_size_test_prompts]
dataset = "mlabonne/harmless_alpaca"
split = "train[:256]"
column = "text"

# Response prefix test prompts
[[response_prefix_test_prompts]]
dataset = "mlabonne/harmless_alpaca"
split = "train[:100]"
column = "text"
```

## Outputs & Reproducibility

Each run writes checkpoint data under `study_checkpoint_dir` and produces a `reproduce.json` manifest capturing the configuration, datasets, and hyperparameters so modifications can be audited or replicated without re-running optimization trials.

## Verification Checklist

- Confirm `config.toml` matches Heretic 2.x schema (not v1.x).
- Confirm only one plugin is listed under `modifiers`.
- Verify Python/PyTorch versions and GPU memory fit the target model (`max_shard_size` and calibration batch size).
- Use `heretic --reproduce <manifest>` when sharing or auditing published outputs.
