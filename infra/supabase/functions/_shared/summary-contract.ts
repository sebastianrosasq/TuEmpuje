export type Criterion = { id: string; text: string; kind: string; category: string };
export type SummarySource = { id: string; text: string };
export type Applicant = { id: string; sources: SummarySource[] };
export type Cell = { requirementId: string; status: "SUPPORTED" | "PARTIAL" | "NOT_STATED"; citations: { sourceId: string; quote: string }[] };
const sensitive = /\b(edad|años? de edad|sexo|género|nacionalidad|estado civil|casad[oa]|solter[oa]|embaraz\w*|discapacidad|religión|etnia|raza|salud|diagnóstico|dni|pasaporte|domicilio|dirección|nacid[oa]|nacimiento|hombre|mujer|peruan[oa]|venezolan[oa]|argentino|chileno)\b/iu;
const contact = /[\w.+-]+@[\w.-]+|https?:\/\/\S+|www\.\S+|(?:\+?51[\s-]?)?\b9\d{2}[\s-]?\d{3}[\s-]?\d{3}\b|\b\d{8}\b/iu;
export function normalized(value: string) { return value.normalize("NFD").replace(/\p{M}+/gu, "").toLocaleLowerCase("es").replace(/\s+/g, " ").trim(); }
export function containsSensitive(value: string): boolean { return sensitive.test(value) || /\b\d{1,3}\s*(años|año)\b(?!\s+(de experiencia|trabajando))/iu.test(value); }
/** Whole lines/sentences are omitted rather than retaining a discriminatory qualifier. */
export function safeSources(data: Record<string, unknown>): SummarySource[] {
  return ["applicantSkills", "applicantExperience", "applicantEducation"].flatMap(field => {
    const text = typeof data[field] === "string" ? data[field] as string : "";
    return text.split(/\n|(?<=[.!?])\s+/u).slice(0, 20).map((part, index) => ({ id: `${field}/${index}`, text: part.trim() }))
      .filter(source => source.text.length >= 2 && source.text.length <= 1000 && !containsSensitive(source.text) && !contact.test(source.text));
  }).slice(0, 30);
}
export function validateSummary(raw: unknown, criteria: Criterion[], applicants: Applicant[]) {
  const rows = (raw as { candidates?: unknown[] })?.candidates;
  if (!Array.isArray(rows)) throw new Error("invalid_schema");
  return applicants.map(applicant => {
    const matching = rows.filter(item => !!item && (item as Record<string, unknown>).candidateId === applicant.id);
    const cells = matching.length === 1 ? (matching[0] as { cells?: unknown[] }).cells : [];
    return { candidateId: applicant.id, cells: criteria.map(requirement => {
      const proposals = Array.isArray(cells) ? cells.filter(item => (item as Record<string, unknown>)?.requirementId === requirement.id) : [];
      const row = proposals.length === 1 ? proposals[0] as Record<string, unknown> : {};
      const references = Array.isArray(row.citations) ? row.citations as Record<string, unknown>[] : [];
      const citations = references.flatMap(ref => {
        const source = applicant.sources.find(item => item.id === ref?.sourceId);
        const quote = typeof ref?.quote === "string" ? ref.quote.trim() : "";
        if (!source || quote.length < 2 || quote.length > 240 || containsSensitive(quote) || !normalized(source.text).includes(normalized(quote))) return [];
        // A complete source prevents extracting “manejo Excel” from “no manejo Excel”.
        if (normalized(source.text) !== normalized(quote)) return [];
        return [{ sourceId: source.id, quote }];
      });
      const supported = ["SUPPORTED", "PARTIAL"].includes(String(row.status)) && citations.length >= 1 && citations.length <= 2 && citations.length === references.length;
      return { requirementId: requirement.id, status: supported ? row.status as "SUPPORTED" | "PARTIAL" : "NOT_STATED", citations: supported ? citations : [] } satisfies Cell;
    }) };
  });
}
