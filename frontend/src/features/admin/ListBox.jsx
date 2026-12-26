import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";

/**
 * The white box around a list: search and tabs at the top, page numbers at the bottom.
 * @param {{name: string, total?: number, isOld?: boolean, error: Error | null, address: object, tabs?: [string, string][],
 *   tabName?: string, isOwnList?: boolean, placeholder?: string, emptyText: string, list?: object, children: any}} props
 *   name: for example "Reviews". address: from useListAddress. tabs: without a choice, the first one counts.
 *   tabName: the part of the address that the tabs change.
 *   isOwnList: each tab has its own list, so an empty one has no button "Show all".
 *   placeholder: only if the list has a search. list: page, size, total and hasMore, only if the list has pages
 */
export function ListBox({ name, total, isOld, error, address, tabs, tabName = "status", isOwnList, placeholder, emptyText, list, children }) {
  const { params, text, change, clear } = address;
  const firstTab = tabs?.[0][0] ?? "";
  const chosen = params.get(tabName) ?? firstTab;
  const isFiltered = text || (chosen !== firstTab && !isOwnList) || params.has("page");
  return (
    <>
      <section className="card list-box">
        {(placeholder || tabs) && (
          <div className={placeholder ? "list-tools" : "list-tools only-tabs"}>
            {placeholder && (
              <ListSearch name={name} placeholder={placeholder} text={text}
                onSearch={(q) => change({ q }, { replace: true })} />
            )}
            {tabs && <ListTabs tabs={tabs} chosen={chosen} onChoose={(tab) => change({ [tabName]: tab })} />}
          </div>
        )}
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {total !== undefined && !isOld && `${total}${list?.hasMore ? " or more" : ""} ${name.toLowerCase()} found`}
        </p>
        {total === 0 && !isOld && (
          <div className="list-message">
            <p>{text ? `We found nothing for "${text}".` : emptyText}</p>
            {isFiltered && (
              <button className="button button-white" onClick={clear}>
                Show all
              </button>
            )}
          </div>
        )}
        {total > 0 && children}
        {total > 0 && list && (
          <PageNumbers list={list} onPage={(page) => change({ page })} onSize={(size) => change({ size })} />
        )}
      </section>
      {list?.hasMore && <p className="quiet">The search shows the newest {total} results. Write one more word to find older ones.</p>}
    </>
  );
}
