"use client";

import { IconeItem, Moedas, NomeItem, useMapaItens } from "@/components/itens";

type Item = { item: string; tipo: "compra" | "venda"; moedas: number; trocas: number; jogadores: number };

export function TabelaItens({ itens }: { itens: Item[] }) {
  const mapa = useMapaItens();
  if (!itens.length) return <p className="text-pedra-500">Nenhuma troca com loja no período.</p>;
  return (
    <div className="overflow-x-auto rounded-xl border border-pedra-700">
      <table className="w-full text-sm">
        <thead className="bg-pedra-800 text-left text-xs uppercase text-pedra-500">
          <tr><th className="p-2">Item</th><th className="p-2">Tipo</th><th className="p-2">Moedas</th><th className="p-2 text-right">Trocas</th><th className="p-2 text-right">Jogadores</th></tr>
        </thead>
        <tbody>
          {itens.map((i) => (
            <tr key={i.tipo + i.item} className="border-t border-pedra-800">
              <td className="p-2"><span className="flex items-center gap-2"><IconeItem id={i.item} tam={20} /><NomeItem id={i.item} mapa={mapa} /></span></td>
              <td className={`p-2 ${i.tipo === "compra" ? "text-sky-300" : "text-amber-300"}`}>{i.tipo === "compra" ? "comprado" : "vendido"}</td>
              <td className="p-2"><Moedas cobre={i.moedas} tam={13} /></td>
              <td className="p-2 text-right font-mono">{i.trocas.toLocaleString("pt-BR")}</td>
              <td className="p-2 text-right font-mono">{i.jogadores}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
