import { useEffect, useRef } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber } from "../../shared/formatters.js";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { priceText } from "./ask/askTexts.js";
import { DaysFilter } from "./DaysFilter.jsx";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { SortSelect } from "./TableHead.jsx";

// With more tabs than this, the admin chooses in a dropdown. Only the tabs with waiting work stay as buttons
const MAX_TABS = 5;

/**
 * The white box around a list: search and filters at the top, page numbers at the bottom. All lists of the admin area use it.
 * @param {{name: string, total?: number, isOld?: boolean, error: Error | null, address: object, tabs?: [string, string, number?][],
 *   tabName?: string, isOwnList?: boolean, chosen?: string, onChoose?: (tab: string) => void, placeholder?: string, onSearch?: (text: string) => void,
 *   onEnter?: (text: string) => boolean, onlyCustomer?: any, days?: string, isComing?: boolean, columns?: object[],
 *   note?: string, emptyText: string, list?: object, children: any}} props
 *   name: for example "Reviews". address: from useListAddress. tabs: see ListTabs. Without a choice, the first one counts.
 *   tabName: the part of the address that the tabs change. chosen, onChoose, onSearch: only if a list needs its own rules.
 *   isOwnList: each tab has its own list, so an empty one has no button "Show all".
 *   placeholder: only if the list has a search. onEnter: see ListSearch. onlyCustomer: a text, if the list shows only one customer.
 *   days, isComing: only if the list has a date, see DaysFilter. columns: see TableHead.
 *   note: one sentence about the search, for example that it found only similar names.
 *   list: page, size, total and hasMore, only if the list has pages
 */
export function ListBox({ name, total, isOld, error, address, tabs, tabName = "status", isOwnList, placeholder, onEnter, onlyCustomer,
  days, isComing, columns, note, emptyText, list, children, ...own }) {
  const { params, text, options, change, clear } = address;
  const firstTab = tabs?.[0][0] ?? "";
  const chosen = own.chosen ?? params.get(tabName) ?? firstTab;
  const choose = own.onChoose ?? ((tab) => change({ [tabName]: tab }));
  const search = own.onSearch ?? ((q) => change({ q }, { replace: true }));
  // Ask Kadai opens a list with a price, for example ?maxPrice=149.99
  const onlyPrice = priceText(options.minPrice && Number(options.minPrice), options.maxPrice && Number(options.maxPrice));
  const isFiltered = Boolean(text || (chosen !== firstTab && !isOwnList) || onlyCustomer || onlyPrice || options.from || options.to);
  const hasManyTabs = tabs?.length > MAX_TABS;
  const box = useRef(null);
  const now = params.toString();

  // Another page, filter or order: the new rows start at the top
  useEffect(() => {
    box.current.querySelector(".row-list, .item-list")?.scrollTo(0, 0);
  }, [now]);

  return (
    <>
      <section className="card list-box" ref={box}>
        {(placeholder || tabs) && (
          <div className="list-tools">
            {placeholder && (
              <ListSearch name={name} placeholder={placeholder} text={text} onSearch={search} onEnter={onEnter} />
            )}
            {hasManyTabs && <TabSelect tabs={tabs} chosen={chosen} onChoose={choose} />}
            {days && <DaysFilter title={days} isComing={isComing} address={address} />}
            {columns?.some((column) => column.sort) && <SortSelect columns={columns} address={address} />}
            {tabs && (
              <ListTabs tabs={hasManyTabs ? tabs.filter(([, , waiting]) => waiting !== undefined) : tabs} chosen={chosen}
                onChoose={choose} label={hasManyTabs ? "Waiting work" : "Status"} />
            )}
            {onlyCustomer && (
              <OnlyThese text={onlyCustomer} label="Show all customers" onRemove={() => change({ customerId: "" })} />
            )}
            {onlyPrice && (
              <OnlyThese text={`Only ${name.toLowerCase()} ${onlyPrice}`} label="Show all prices"
                onRemove={() => change({ minPrice: "", maxPrice: "" })} />
            )}
            <div className={isFiltered ? "list-found" : "visually-hidden"}>
              <p role="status">
                {total !== undefined && !isOld && `${formatNumber(total)}${list?.hasMore ? " or more" : ""} found`}
                {!isOld && list?.correctedText && ` for "${list.correctedText}"`}
              </p>
              {isFiltered && (
                <button className="link-button" onClick={clear}>
                  Clear filters
                </button>
              )}
            </div>
          </div>
        )}
        <ErrorMessage error={error} />
        {note && <p className="search-note">{note}</p>}
        {total === undefined && !error && <Loading shape="table" />}
        {total === 0 && !isOld && (
          <div className="list-message">
            <p>{text ? `We found nothing for "${text}".` : emptyText}</p>
            {(isFiltered || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all
              </button>
            )}
          </div>
        )}
        {total > 0 && children}
        {total > 0 && list && <PageNumbers list={list} onChange={change} />}
      </section>
      {list?.hasMore && <p className="quiet">The search shows only {total} results. Write one more word to find the others.</p>}
    </>
  );
}

/** A filter that another page has chosen, with a button that removes it. */
function OnlyThese({ text, label, onRemove }) {
  return (
    <p className="only-customer">
      {text}
      <button className="clear-button" aria-label={label} onClick={onRemove}>
        <Icon name="close" />
      </button>
    </p>
  );
}

function TabSelect({ tabs, chosen, onChoose }) {
  return (
    <label className="list-select">
      Status
      <select value={chosen} onChange={(event) => onChoose(event.target.value)}>
        {tabs.map(([tab, title]) => (
          <option key={tab} value={tab}>
            {title}
          </option>
        ))}
      </select>
    </label>
  );
}
