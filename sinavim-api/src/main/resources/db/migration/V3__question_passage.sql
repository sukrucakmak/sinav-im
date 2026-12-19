-- Okuma metni: okuduğunu anlama sorularında soru ve şıkların üstünde ayrı kutuda gösterilir.
ALTER TABLE question ADD COLUMN passage TEXT;
