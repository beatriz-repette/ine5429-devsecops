# Compila o relatório final da PoC.
#
#   make           → compila o PDF (pdflatex → biber → pdflatex × 2)
#   make clean     → remove os intermediários do LaTeX
#   make distclean → remove intermediários + o PDF
#
# Requer pdflatex e biber no PATH (texlive-latex-extra, texlive-bibtex-extra,
# biber, texlive-lang-portuguese, texlive-fonts-recommended).

TEX  := relatorio-final
LATEX := pdflatex -interaction=nonstopmode -halt-on-error
AUX  := $(TEX).aux $(TEX).bcf $(TEX).bbl $(TEX).blg $(TEX).log \
        $(TEX).out $(TEX).toc $(TEX).run.xml

.PHONY: all clean distclean

all: $(TEX).pdf

# Recompila sempre que o .tex, o .bib ou alguma figura mudar.
$(TEX).pdf: $(TEX).tex ref.bib $(wildcard figuras-ia/*.png) $(wildcard ../benchmark/resultados/*.png)
	$(LATEX) $(TEX).tex
	biber $(TEX)
	$(LATEX) $(TEX).tex
	$(LATEX) $(TEX).tex

clean:
	rm -f $(AUX)

distclean: clean
	rm -f $(TEX).pdf
