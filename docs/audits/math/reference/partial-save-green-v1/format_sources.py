"""Bounded indentation cleanup for the new try bodies only."""
from pathlib import Path

for name in ('UpdateUnitPreferencesUseCase', 'SelectActiveProfileUseCase'):
    path = Path('core/domain/src/main/java/com/eli/ballisticspec/domain/usecase') / (name + '.kt')
    text = path.read_text(encoding='utf-8')
    start = text.index('        try {\n') + len('        try {\n')
    end = text.index('        } catch (cancelled:')
    text = text[:start] + ''.join('    ' + line if line.strip() else line for line in text[start:end].splitlines(keepends=True)) + text[end:]
    path.write_text(text, encoding='utf-8', newline='')

path = Path('feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/FavoritesScreen.kt')
text = path.read_text(encoding='utf-8')
start = text.index('                            BallisticSpecEmptyState(\n')
end = text.index('                            }\n                        } else {', start)
text = text[:start] + ''.join('    ' + line if line.strip() else line for line in text[start:end].splitlines(keepends=True)) + text[end:]
path.write_text(text, encoding='utf-8', newline='')
