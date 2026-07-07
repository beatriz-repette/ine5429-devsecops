# Compila os slides da apresentação.
#   make            → gera slides.pdf (pdflatex × 2, para numeração/sumário)
#   make clean      → remove intermediários
#   make distclean  → remove intermediários + PDF
#
# Requer pdflatex no PATH (texlive-latex-recommended + texlive-latex-extra).

TEX   := slides
LATEX := pdflatex -interaction=nonstopmode -halt-on-error
AUX   := $(TEX).aux $(TEX).log $(TEX).nav $(TEX).out $(TEX).snm $(TEX).toc \
         $(TEX).vrb

.PHONY: all clean distclean

all: $(TEX).pdf

$(TEX).pdf: $(TEX).tex $(wildcard ../relatorio/figuras-ia/*.png)
	$(LATEX) $(TEX).tex
	$(LATEX) $(TEX).tex

clean:
	rm -f $(AUX)

distclean: clean
	rm -f $(TEX).pdf
