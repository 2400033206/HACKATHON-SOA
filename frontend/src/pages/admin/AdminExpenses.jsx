import { useState, useEffect } from "react";
import { Icon } from "../../components/common/Icons";
import { expenseAPI } from "../../api/expenses";
import { categoryAPI } from "../../api/categories";
import AppLayout from "../../components/layout/AppLayout";
import StatusBadge from "../../components/common/StatusBadge";
import Loading from "../../components/common/Loading";

function formatExpenseDate(value) {
  const [year, month, day] = value.split("-").map(Number);
  return new Intl.DateTimeFormat("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  }).format(new Date(year, month - 1, day));
}

function formatExpenseDescription(description, expenseDate) {
  if (!description.startsWith("DEMO SAMPLE - ")) return description;
  const [year, month] = expenseDate.split("-").map(Number);
  const monthLabel = new Intl.DateTimeFormat("en-IN", {
    month: "short",
    year: "numeric",
  }).format(new Date(year, month - 1, 1));
  return description.replace(/^DEMO SAMPLE - \d{4}-\d{2}/, `DEMO SAMPLE - ${monthLabel}`);
}

export default function AdminExpenses() {
  const [data, setData]   = useState({ content:[], totalPages:0 });
  const [categories, setCategories] = useState({});
  const [categoryError, setCategoryError] = useState("");
  const [page, setPage]   = useState(0);
  const [loading, setLoad]= useState(true);

  useEffect(()=>{
    setLoad(true);
    expenseAPI.getAll(page,15).then(r=>setData(r.data?.data||{content:[],totalPages:0})).finally(()=>setLoad(false));
  },[page]);

  useEffect(()=>{
    categoryAPI.getAll()
      .then(r=>{
        const items = r.data?.data;
        if (!Array.isArray(items)) throw new Error("Category service returned invalid data.");
        setCategories(Object.fromEntries(items.map(category=>[category.id,category.name])));
      })
      .catch(error=>setCategoryError(error.response?.data?.message || error.message || "Unable to load category names."));
  },[]);

  const total = data.content.reduce((s,e)=>s+Number(e.amount||0),0);

  return (
    <AppLayout title="All Expenses (Admin)">
      <div className="card">
        <div className="card-header">
          <div><div className="card-title" style={{display:"flex",alignItems:"center",gap:8}}><Icon name="layers" size={16} /> All Expenses — System Admin View</div>
            <div className="card-subtitle">Showing page {page+1}  Total on page: {total.toLocaleString("en-IN")}</div></div>
        </div>
        {loading ? <Loading /> : data.content.length===0 ? (
          <div className="empty-state"><div className="empty-icon"><Icon name="receipt" size={48} style={{opacity:0.35}} /></div><div className="empty-text">No expenses</div></div>
        ) : (
          <>
            {categoryError && <div className="alert alert-warning" role="status">Category names could not be refreshed. Showing saved category labels.</div>}
            <div className="table-wrap">
              <table>
                <thead><tr><th>Exp #</th><th>Employee</th><th>Dept</th><th>Description</th><th>Category</th><th>Amount</th><th>Date</th><th>Status</th></tr></thead>
                <tbody>
                  {data.content.map(e=>(
                    <tr key={e.id}>
                      <td style={{color:"var(--accent-blue)",fontWeight:600}}>{e.expenseNumber}</td>
                      <td>{e.employeeName}</td>
                      <td style={{color:"var(--text-muted)"}}>{e.department}</td>
                      <td style={{maxWidth:180}}>{formatExpenseDescription(e.description, e.expenseDate)}</td>
                      <td>{e.categoryName && e.categoryName !== "Unknown" ? e.categoryName : categories[e.categoryId] || e.categoryName || "—"}</td>
                      <td style={{fontWeight:700}}>&#8377;{Number(e.amount).toLocaleString("en-IN")}</td>
                      <td>{formatExpenseDate(e.expenseDate)}</td>
                      <td><StatusBadge status={e.status}/></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {data.totalPages>1 && (
              <div className="pagination">
                {[...Array(data.totalPages)].map((_,i)=>(
                  <button key={i} className={`page-btn${page===i?" active":""}`} onClick={()=>setPage(i)}>{i+1}</button>
                ))}
              </div>
            )}
          </>
        )}
      </div>
    </AppLayout>
  );
}